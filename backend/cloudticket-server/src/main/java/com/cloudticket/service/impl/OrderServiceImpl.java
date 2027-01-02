package com.cloudticket.service.impl;

import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.core.util.DesensitizedUtil;
import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.exception.MqBizException;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.mapper.*;
import com.cloudticket.pojo.dto.*;
import com.cloudticket.pojo.entity.*;
import com.cloudticket.pojo.enums.*;
import com.cloudticket.pojo.vo.*;
import com.cloudticket.rocketmq.MqProducer;
import com.cloudticket.service.*;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Orders> implements OrderService {

    /** 待支付订单有效期（分钟） */
    private static final int PAY_EXPIRE_MINUTES = 15;
    private static final String ORDER_VO_STATUS_DESC="处理中";
    private static final int STOCK_NO_STOCK=1;
    private static final int STOCK_OVER_LIMIT=2;
    private static final int STOCK_IDCARD_DUPLICATE=3;
    private static final int STOCK_LOADED=5;
    private static final int STOCK_SALE_ENDED = 6;

    @Autowired
    OrderMapper orderMapper;

    @Autowired
    OrderItemMapper orderItemMapper;

    @Autowired
    SessionMapper sessionMapper;

    @Autowired
    ShowInfoMapper showInfoMapper;

    @Autowired
    AttendeeMapper attendeeMapper;

    @Autowired
    TicketCategoryMapper ticketCategoryMapper;

    @Autowired
    StockMapper stockMapper;

    @Autowired
    TicketMapper ticketMapper;

    @Autowired
    PaymentMapper paymentMapper;

    @Autowired
    UserMapper userMapper;

    @Autowired
    StockService stockService;

    @Autowired
    MqProducer mqProducer;

    @Autowired
    RedisTemplate redisTemplate;

    @Autowired
    LocalMessageService localMessageService;

    @Autowired
    UserCouponService userCouponService;

    @Autowired
    UserCouponMapper userCouponMapper;

    @Autowired
    @Lazy
    PaymentService paymentService;

    @Autowired
    TransactionTemplate transactionTemplate;



    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserCreateOrderVO orderCreate(OrderCreateDTO orderCreateDTO) {

        Long sessionId = orderCreateDTO.getSessionId();
        Long currentId = BaseContext.getCurrentId();

        List<String> strings = orderCreateDTO.getItems().stream()
                .map(i -> i.getCategoryId() + ":" + i.getAttendeeIds().stream().sorted().toList())
                .sorted().toList();
        //防止重复下单token标记字符串(场次id+下单人id+各个票档id和观影人id列表)
        String raw = currentId + "|" + sessionId + "|" + strings;
        String fingerprint= DigestUtil.md5Hex(raw);
        String key="order:dedup:"+fingerprint;
        Boolean first = redisTemplate.opsForValue().setIfAbsent(key, 1, 10, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(first)) {
            throw new BaseException("请勿重复提交，请稍后再试");
        }

        // ===== ① 场次 + 演出：判空 / 状态 / 时间窗口 =====
        ShowSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BaseException("该场次不存在");
        }
        ShowInfo showInfo = showInfoMapper.selectById(session.getShowId());
        if (showInfo == null) {
            throw new BaseException("该演出不存在");
        }
        if (showInfo.getStatus() != ShowStatus.ON_SALE.getCode()) {
            log.warn("下单失败：演出未销售中 showId={} status={}", showInfo.getId(), showInfo.getStatus());
            throw new BaseException("该演出未处于销售中");
        }
        if (session.getStatus() != SessionStatus.ON_SALE.getCode()) {
            log.warn("下单失败：场次未销售中 sessionId={} status={}", sessionId, session.getStatus());
            throw new BaseException("该场次未处于销售中");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(session.getSaleStartTime()) || now.isAfter(session.getSaleEndTime())) {
            throw new BaseException("未处于该场次售票时间");
        }

        List<OrderItemCreateDTO> items = orderCreateDTO.getItems();

        // ===== ② 拍平 + 本单判重（同一观演人不能重复选择） =====
        List<Long> allAttendeeIds = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (OrderItemCreateDTO item : items) {
            for (Long attendeeId : item.getAttendeeIds()) {
                if (!seen.add(attendeeId)) {
                    throw new BaseException("同一观演人不能重复选择");
                }
                allAttendeeIds.add(attendeeId);
            }
        }

        // ===== ③ 观演人归属（一次查全部，别人的查不出来） =====

        List<Attendee> attendees = attendeeMapper.selectList(
                new LambdaQueryWrapper<Attendee>()
                        .in(Attendee::getId, allAttendeeIds)
                        .eq(Attendee::getUserId, currentId));
        if (attendees.size() != allAttendeeIds.size()) {
            throw new BaseException("观演人不存在");
        }
        Map<Long, Attendee> attendeeMap = attendees.stream()
                .collect(Collectors.toMap(Attendee::getId, a -> a));

        // ===== ④ 证件号判重（两条通讯录同身份证）+ 历史订单判重 =====
        List<String> idCards = attendees.stream().map(Attendee::getIdCardNo).toList();
        if (new HashSet<>(idCards).size() != idCards.size()) {
            log.warn("同一订单证件重复 userId={} sessionId={} idCards={}", currentId, sessionId, idCards);
            throw new BaseException("同一身份证件不能重复购买");
        }
        if (orderItemMapper.selectCounts(sessionId, idCards) > 0) {
            log.warn("观演人已购买过该场次 userId={} sessionId={} idCards={}", currentId, sessionId, idCards);
            throw new BaseException("该观演人已购买过该场次");
        }

        // ===== ⑤ 票档：存在 / 属于该演出 =====
        List<Long> categoryIds = items.stream()
                .map(OrderItemCreateDTO::getCategoryId)
                .distinct()
                .toList();
        List<TicketCategory> categories = ticketCategoryMapper.selectByIds(categoryIds);
        if (categories.size() != categoryIds.size()) {
            throw new BaseException("票档不存在");
        }
        Map<Long, TicketCategory> categoryMap = categories.stream()
                .collect(Collectors.toMap(TicketCategory::getId, c -> c));
        for (TicketCategory category : categories) {
            if (!category.getShowId().equals(showInfo.getId())) {
                throw new BaseException("票档不属于该演出");
            }
        }

        // ===== ⑥ 限购：按档聚合本单人数（防"同档拆多个 item"绕过） =====
        Map<Long, Integer> currentMap = new HashMap<>();
        for (OrderItemCreateDTO item : items) {
            currentMap.merge(item.getCategoryId(), item.getAttendeeIds().size(), Integer::sum);
        }
        Map<Long, Integer> historyMap = orderItemMapper.selectHistoryCount(sessionId, currentId, categoryIds)
                .stream()
                .collect(Collectors.toMap(CategoryCountVO::getCategoryId, CategoryCountVO::getCnt));
        for (Map.Entry<Long, Integer> entry : currentMap.entrySet()) {
            TicketCategory category = categoryMap.get(entry.getKey());
            int history = historyMap.getOrDefault(entry.getKey(), 0);
            if (history + entry.getValue() > category.getLimitPerUser()) {
                log.warn("超出限购 userId={} sessionId={} categoryId={} 已购={} 本次={} 限购={}",
                        currentId, sessionId, entry.getKey(), history, entry.getValue(), category.getLimitPerUser());
                throw new BaseException("票档「" + category.getName() + "」超出限购数量");
            }
        }
        // ===== ⑦ 金额：服务端重算（价格取 DB，不信前端） =====
        BigDecimal amount = BigDecimal.ZERO;
        BigDecimal discount=BigDecimal.ZERO;
        UserCoupon userCoupon=new UserCoupon();
        for (Map.Entry<Long, Integer> entry : currentMap.entrySet()) {
            amount = amount.add(categoryMap.get(entry.getKey()).getPrice()
                    .multiply(BigDecimal.valueOf(entry.getValue())));
        }
        if(orderCreateDTO.getUserCouponId()!=null){
            userCoupon=userCouponService.getById(orderCreateDTO.getUserCouponId());
            if(userCoupon==null|| !currentId.equals(userCoupon.getUserId())){
                throw new BaseException("该券不存在/不可使用");
            }
            if (userCoupon.getStatus()!=UserCouponStatus.UNUSED.getCode()){
                throw new BaseException("该券的状态不可用");
            }
            if(userCoupon.getExpireTime().isBefore(LocalDateTime.now())){
                throw new BaseException("该券已过期");
            }

            if (amount.compareTo(userCoupon.getMinAmount())<0){
                throw new BaseException("目前金额还未达到用券门槛");
            }
            discount=amount.min(userCoupon.getReduceAmount());
        }

        BigDecimal payAmount = amount.subtract(discount);
        // 已领取的券保留原金额快照，预扣库存前再校验一次实付金额。
        if (payAmount.signum() <= 0) {
            throw new BaseException("订单实付金额必须大于0，请更换优惠券");
        }
        String orderNo=generateOrderNo();
        // 支付截止时间：同步段算一次，消息和返回共用（重试不漂移）
        LocalDateTime expireTime = LocalDateTime.now().plusMinutes(PAY_EXPIRE_MINUTES);
        //判定是不是vip
        User user = userMapper.selectById(currentId);
        boolean isVip = user.getVipLevel() != null && user.getVipLevel() == 1
                && user.getVipExpireTime() != null
                && user.getVipExpireTime().isAfter(LocalDateTime.now());
        // ① 按票档聚合证件（同票档拆多个 item 也能合并）
        Map<Long, List<String>> cardsByCategory = new LinkedHashMap<>();
        Map<Long, List<Long>> attendeeIdsByCategory = new LinkedHashMap<>();
        for (OrderItemCreateDTO item : items) {
            for (Long aid : item.getAttendeeIds()) {
                cardsByCategory.computeIfAbsent(item.getCategoryId(), k -> new ArrayList<>())
                        .add(attendeeMap.get(aid).getIdCardNo());
                attendeeIdsByCategory.computeIfAbsent(item.getCategoryId(), k -> new ArrayList<>()).add(aid);
            }
        }
        List<StockDeductDTO> list=new ArrayList<>();
        try {
            for (Map.Entry<Long,List<String>> entry:cardsByCategory.entrySet()){
                StockDeductDTO dto = StockDeductDTO.builder()
                        .sessionId(sessionId)
                        .categoryId(entry.getKey())
                        .qty(entry.getValue().size())
                        .userId(currentId)
                        .vip(isVip)
                        .limitPerUser(categoryMap.get(entry.getKey()).getLimitPerUser())
                        .idCards(entry.getValue())
                        .orderNo(orderNo)
                        .saleEndTime(session.getSaleEndTime())
                        .build();
                int success = stockService.deduct(dto);
                if (success!=0){
                    // 更好：按 code 给具体原因
                    switch (success) {
                        case STOCK_NO_STOCK: throw new BaseException("票档售罄");
                        case STOCK_OVER_LIMIT: throw new BaseException("超出限购");
                        case STOCK_IDCARD_DUPLICATE: throw new BaseException("该证件已购买过本场次");
                        case STOCK_LOADED: throw new BaseException("该场次未开售");
                        case STOCK_SALE_ENDED: throw new BaseException("该场次已停售");
                        default: throw new BaseException("下单失败，请重试");
                    }
                }
                list.add(dto);
            }
            int memQty=0,realQty=0;
            List<OrderCreateItemMessage> list1=new ArrayList<>();
            for (Map.Entry<Long,List<Long>> entry:attendeeIdsByCategory.entrySet()){
                StockFlowDTO flow = stockService.flow(orderNo,entry.getKey());
                memQty+= flow.getMemberQty();
                realQty+=flow.getRealQty();
                OrderCreateItemMessage message = OrderCreateItemMessage.builder()
                        .categoryId(entry.getKey())
                        .attendeeIds(entry.getValue())
                        .memberQty(flow.getMemberQty())
                        .realQty(flow.getRealQty())
                        .build();
                list1.add(message);
            }
            OrderCreateMessage message = OrderCreateMessage
                    .builder()
                    .orderNo(orderNo)
                    .userId(currentId)
                    .merchantId(showInfo.getMerchantId())
                    .showId(showInfo.getId())
                    .sessionId(sessionId)
                    .memberQty(memQty)
                    .realQty(realQty)
                    .amount(amount)
                    .payAmount(payAmount)
                    .reduceAmount(discount)
                    .couponId(userCoupon.getCouponId())
                    .userCouponId(userCoupon.getId())
                    .expireTime(expireTime)
                    .items(list1)
                    .build();
            mqProducer.sendSync("cloudticket-order:CREATE",message,orderNo);
        } catch (Exception e) {
            // 无论业务失败还是系统异常，已扣成功的都回滚
            for (StockDeductDTO d : list) {
                try {
                    stockService.rollback(d);
                } catch (Exception ex) {
                    log.error("下单失败回滚库存异常 orderNo={} categoryId={}", orderNo, d.getCategoryId(), ex);
                }
            }
            if (e instanceof BaseException be) {
                throw be;                       // 业务异常：保留原有提示文案
            }
            log.error("下单扣库存系统异常 orderNo={}", orderNo, e);
            throw new BaseException("系统繁忙，请重试");
        }

        // ⑫ 返回"排队中"
        return UserCreateOrderVO.builder()
                .orderNo(orderNo)
                .orderId(null)
                .payAmount(payAmount)
                .expireTime(expireTime)
                .status(0)
                .statusDesc(ORDER_VO_STATUS_DESC)
                .tip("订单已提交，正在为您锁定票位，请稍候")
                .discountAmount(discount)
                .build();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void processPaySuccess(String orderNo, String tradeNo, BigDecimal totalAmount, Map<String, String> params) {
        //1.查询订单（支付回调是系统调用，无用户上下文；归属校验在"发起支付"时做）
        Orders order = orderMapper
                .selectOne(new LambdaQueryWrapper<Orders>().eq(Orders::getOrderNo, orderNo));
        if (order == null) {
            throw new BaseException("该订单不存在");
        }
        // 金额校验（防篡改：回调金额必须与订单实付一致）
        if (totalAmount != null && order.getPayAmount().compareTo(totalAmount) != 0) {
            log.error("回调金额不一致 orderNo={} 订单={} 回调={}", orderNo, order.getPayAmount(), totalAmount);
            throw new BaseException("金额不一致");
        }
        Integer status = order.getStatus();
        if(status==OrderStatus.CANCELLED.getCode()){
            log.error("支付成功但订单已取消，需要退款 orderNo={} tradeNo={}", orderNo, tradeNo);
            return;
        }
        if(status!=OrderStatus.WAIT_PAY.getCode()){
            // 已支付 / 已出票 / 已核销 / 已完成 / 退款中 / 已退款 → 统一视为"已支付过"
            log.info("重复回调（订单已是 {}），幂等返回 orderNo={}", status, orderNo);
            return;
        }
        //2.修改订单状态为已支付
        Boolean success=lambdaUpdate().set(Orders::getPayTime,LocalDateTime.now())
                .set(Orders::getStatus,OrderStatus.PAID.getCode())
                .eq(Orders::getId,order.getId())
                .eq(Orders::getStatus,OrderStatus.WAIT_PAY.getCode())
                .update();
        if(!success){
            log.info("重复回调或已处理 orderNo={}", orderNo);
            return;
        }
        //3,创建流水
        Payment payment = Payment.builder()
                .outTradeNo(orderNo)                    // 商户订单号（唯一索引，防重复回调）
                .tradeNo(tradeNo)                       // 支付宝交易号（mock 为 MOCK_xxx）
                .orderId(order.getId())
                .amount(order.getPayAmount())
                .status(PaymentStatus.SUCCESS.getCode())
                .payTime(LocalDateTime.now())
                .callbackTime(LocalDateTime.now())
                .callbackBody(JSON.toJSONString(params)) // 回调原始报文（排查/对账）
                .build();
        paymentMapper.insert(payment);
        //3.VIP 虚拟订单：直接完成 + 会员生效（不走出票）
        if (order.getOrderType() != null && order.getOrderType() == OrderType.VIP.getCode()) {
            lambdaUpdate().set(Orders::getStatus, OrderStatus.FINISHED.getCode())
                    .eq(Orders::getStatus, OrderStatus.PAID.getCode())
                    .eq(Orders::getId, order.getId()).update();

            VipPlanStatus plan = VipPlanStatus.of(order.getVipPlanCode());
            if (plan == null) {
                throw new BaseException("会员档位不存在");
            }

            //加入mysql的行锁
            User user = userMapper.selectOne(
                    Wrappers.lambdaQuery(User.class)
                            .eq(User::getId, order.getUserId())
                            .last("FOR UPDATE")
            );
            if (user == null) {
                throw new BaseException("用户不存在");   // 防 NPE（NPE 会回滚整单）
            }
            LocalDateTime nowTime = LocalDateTime.now();
            LocalDateTime base = (user.getVipExpireTime() != null && user.getVipExpireTime().isAfter(nowTime))
                    ? user.getVipExpireTime() : nowTime;
            user.setVipLevel(1);
            user.setVipExpireTime(base.plusMonths(plan.getMonths()));
            userMapper.updateById(user);
            log.info("会员支付成功 orderNo={} userId={} plan={} amount={}",
                    orderNo, order.getUserId(), order.getVipPlanCode(), order.getPayAmount());
            return;
        }
        //4.创建票次
        List<OrderItem> items = orderItemMapper
                .selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId,order.getId()));
        for (OrderItem item : items) {
            Ticket ticket = Ticket.builder()
                    .ticketNo(generateTicketNo())
                    .orderId(order.getId())
                    .userId(order.getUserId())
                    .sessionId(order.getSessionId())
                    .categoryId(item.getCategoryId())
                    .pool(item.getPool())          // 票来源池从订单明细复制（退票按此回补）
                    .price(item.getUnitPrice())
                    .attendeeName(item.getAttendeeName())
                    .idCardNo(item.getIdCardNo())
                    .status(TicketStatus.VALID.getCode())
                    .build();
            ticketMapper.insert(ticket);
        }
        //4.直接出票
        Boolean issued=lambdaUpdate().set(Orders::getStatus, OrderStatus.ISSUED.getCode())
                .eq(Orders::getId, order.getId()).eq(Orders::getStatus, OrderStatus.PAID.getCode()).update();
        if (!issued) {
            log.warn("出票状态流转跳过（状态已变）orderNo={}", orderNo);
        }else{
            log.info("订单支付成功 orderNo={} payAmount={} tickets={}",
                    orderNo, order.getPayAmount(), items.size());
        }
        // 取演出名（消息自包含，通知/播报消费者不必再查库）
        ShowInfo payShow = showInfoMapper.selectById(order.getShowId());
        String showTitle = payShow != null ? payShow.getTitle() : "未知演出";

        // 取用户手机号并脱敏（播报用；消息里不出现完整号码）
        User payUser = userMapper.selectById(order.getUserId());
        String userPhone = (payUser != null && payUser.getPhone() != null)
                ? DesensitizedUtil.mobilePhone(payUser.getPhone())
                : "匿名用户";

        localMessageService.sendMessage(
                orderNo + ":PAY_SUCCESS",                                  // biz_no：唯一
                "cloudticket-order:PAY_SUCCESS",                           // topic:tag
                PaySuccessMessage.builder()
                        .orderNo(orderNo)
                        .userId(order.getUserId())
                        .merchantId(order.getMerchantId())
                        .showId(order.getShowId())
                        .showTitle(showTitle)
                        .userPhone(userPhone)
                        .payAmount(order.getPayAmount())
                        .payTime(LocalDateTime.now().toString())
                        .build());

    }

    @Override
    public CursorPageResult<UserOrderVO> orderUserPage(UserOrderPageQuery userOrderPageQuery) {
        // 每页条数：默认 10，上限 50
        int limit = (userOrderPageQuery.getLimit() == null || userOrderPageQuery.getLimit() <= 0)
                ? 10 : Math.min(userOrderPageQuery.getLimit(), 50);

        // 游标分页：多查 1 条用于判断"是否还有更多"
        List<UserOrderVO> rows = orderMapper.selectUserOrderPage(
                BaseContext.getCurrentId(), userOrderPageQuery.getStatus(),
                userOrderPageQuery.getCursor(), limit + 1);

        //如果有多查一条,说明还有后续数据,还需要后续游标
        String nextCursor =null;
        boolean hasMore = rows.size() > limit;
        if (hasMore) {
            rows = new ArrayList<>(rows.subList(0, limit));
            nextCursor=String.valueOf(rows.get(rows.size() - 1).getOrderId());
        }
        rows.forEach(vo -> vo.setStatusDesc(OrderStatus.of(vo.getStatus()).getDesc()));
        return CursorPageResult.<UserOrderVO>builder()
                .rows(rows)
                .nextCursor(nextCursor)
                .hasMore(hasMore)
                .build();
    }

    @Override
    public void orderCancel(String orderNo) {
        // 先按 orderNo + 归属查订单，拿内部 id
        Orders order = getOne(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getOrderNo, orderNo)
                .eq(Orders::getUserId, BaseContext.getCurrentId()));
        if (order == null) {
            throw new BaseException("订单不存在");
        }
        if (!order.getStatus().equals(OrderStatus.WAIT_PAY.getCode())){
            throw new BaseException("当前订单状态不允许取消");
        }
        //用于关闭支付宝交易
        if(!paymentService.tryCloseTrade(orderNo)){
            throw new BaseException("订单暂时无法取消，请刷新订单状态后重试");
        }
        transactionTemplate.executeWithoutResult(status -> {
            doCancel(order);
        });
    }



    @Override
    public MerchantOrderDetailVO selectOrder(Long id) {
        MerchantOrderDetailVO merchantOrderVO=orderMapper.selectMerchantOrder(id,BaseContext.getCurrentId());
        if (merchantOrderVO == null) {
            throw new BaseException("订单不存在");
        }
        merchantOrderVO.setStatusDesc(OrderStatus.of(merchantOrderVO.getStatus()).getDesc());
        // 买家昵称脱敏（契约 8.3：买家信息脱敏）
        if (merchantOrderVO.getBuyer() != null) {
            merchantOrderVO.getBuyer().setNickname(maskNickname(merchantOrderVO.getBuyer().getNickname()));
        }
        List<MerchantTicketVO> merchantTickets=ticketMapper.selectMerchant(id,BaseContext.getCurrentId());
        merchantTickets.forEach(t->{
            t.setStatusDesc(TicketStatus.of(t.getStatus()).getDesc());
            t.setPoolDesc(StockPool.of(t.getPool()) == null ? null : StockPool.of(t.getPool()).getDesc());
        });
        merchantOrderVO.setTickets(merchantTickets);
        return merchantOrderVO;
    }

    @Override
    public PageResult<AdminVipOrderVO> vipOrderPage(OrderVipPageQuery orderVipPageQuery) {
        Page<AdminVipOrderVO> page = new Page<>(orderVipPageQuery.getPageNum(), orderVipPageQuery.getPageSize());
        IPage<AdminVipOrderVO> result = orderMapper.selectAdminVip(page, orderVipPageQuery);
        result.getRecords().forEach(vo -> {
            vo.setStatusDesc(OrderStatus.of(vo.getStatus()).getDesc());
            VipPlanStatus plan = VipPlanStatus.of(vo.getVipPlanCode());
            if (plan != null) {
                vo.setPlanName(plan.getPlanName());
                vo.setMonths(plan.getMonths());
            }
            vo.setPhone(maskPhone(vo.getPhone()));
        });
        return new PageResult<>((int) result.getTotal(), result.getRecords());
    }

    @Override
    public UserCreateVipVO userVipCreate(UserVipCreateDTO userVipCreateDTO) {
        VipPlanStatus status = VipPlanStatus.of(userVipCreateDTO.getPlanCode());
        if (status == null) {
            throw new BaseException("会员档位不存在");
        }
        Orders orders= Orders.builder()
                .orderNo(generateOrderNo())
                .userId(BaseContext.getCurrentId())
                .orderType(OrderType.VIP.getCode())
                .memberQty(0)
                .realQty(0)          // VIP 虚拟订单：无库存池
                .amount(status.getPrice())
                .payAmount(status.getPrice())
                .vipPlanCode(userVipCreateDTO.getPlanCode())
                .status(OrderStatus.WAIT_PAY.getCode())
                .expireTime(LocalDateTime.now().plusMinutes(15))
                .build();
        orderMapper.insert(orders);
        UserCreateVipVO userCreateVipVO=new UserCreateVipVO();
        BeanUtils.copyProperties(orders,userCreateVipVO);
        userCreateVipVO.setOrderId(orders.getId());
        log.info("会员下单 orderNo={} userId={} plan={} amount={}",
                orders.getOrderNo(), orders.getUserId(), orders.getVipPlanCode(), orders.getPayAmount());
        return userCreateVipVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createOrderFromMq(OrderCreateMessage body) {
        LambdaQueryWrapper<Orders> eq = Wrappers.lambdaQuery(Orders.class).eq(Orders::getOrderNo, body.getOrderNo());
        if (exists(eq)){
            log.info("幂等命中 orderNo={}", body.getOrderNo());   // 打日志（观察重复率）
            return;
        }
        // ① 批量查观演人（所有票档的 attendeeIds 合并去重）
        List<Long> allAttendeeIds = body.getItems().stream()
                .flatMap(i -> i.getAttendeeIds().stream())
                .distinct().toList();
        Map<Long,Attendee>attendeeMap = attendeeMapper.selectBatchIds(allAttendeeIds).stream()
                .collect(Collectors.toMap(Attendee::getId, a -> a));
        try {
            Orders order = Orders.builder()
                    .orderNo(body.getOrderNo())
                    .userId(body.getUserId())
                    .merchantId(body.getMerchantId())
                    .showId(body.getShowId())
                    .sessionId(body.getSessionId())
                    .orderType(1)      // 1 演出票
                    .memberQty(body.getMemberQty())
                    .realQty(body.getRealQty())
                    .amount(body.getAmount())
                    .discountAmount(body.getReduceAmount())
                    .payAmount(body.getPayAmount())
                    .status(OrderStatus.WAIT_PAY.getCode())
                    .expireTime(body.getExpireTime())
                    .couponId(body.getCouponId())
                    .userCouponId(body.getUserCouponId())
                    .build();
            orderMapper.insert(order);
            if(body.getCouponId()!=null && body.getUserCouponId()!=null){
                int row=userCouponMapper.updateUse(order.getId(),body.getUserCouponId());
                if (row==0){
                    throw new MqBizException("该券核销异常");
                }
            }

            // ② 批量查票档单价
            List<Long> categoryIds = body.getItems().stream()
                    .map(OrderCreateItemMessage::getCategoryId)
                    .distinct().toList();
            Map<Long, BigDecimal> categoryMap = ticketCategoryMapper.selectByIds(categoryIds).stream()
                    .collect(Collectors.toMap(TicketCategory::getId, TicketCategory::getPrice));
            List<OrderItem> list=new ArrayList<>();
            for (OrderCreateItemMessage message:body.getItems()) {
                int rows = stockMapper.saveCount(body.getSessionId(), message.getCategoryId(), message.getRealQty(), message.getMemberQty());
                if (rows == 0) {
                    log.warn("库存不足 showId={} sessionId={} categoryId={} realqty={} memqty={}",
                            body.getShowId(),body.getSessionId(), message.getCategoryId(), body.getRealQty(),body.getMemberQty());
                    throw new MqBizException("库存不足");
                }
                int remainMember = message.getMemberQty();
                for (Long attendeeId : message.getAttendeeIds()) {
                    int pool = remainMember > 0 ? 2 : 1;
                    if (remainMember > 0) remainMember--;
                    OrderItem orderItem = OrderItem.builder()
                            .orderId(order.getId())
                            .categoryId(message.getCategoryId())
                            .pool(pool)
                            .unitPrice(categoryMap.get(message.getCategoryId()))
                            .attendeeName(attendeeMap.get(attendeeId).getName())
                            .idCardNo(attendeeMap.get(attendeeId).getIdCardNo())
                            .build();
                    list.add(orderItem);
                }
            }
            orderItemMapper.insert(list);
        } catch (MqBizException e) {
            //业务永久失败：先回补 Redis（撤销预扣），再抛给基类落表
            for (OrderCreateItemMessage item : body.getItems()) {
                // 该票档的证件列表（和 Lua 扣减时传的是同一批）
                List<String> cards = item.getAttendeeIds().stream()
                        .map(id -> attendeeMap.get(id).getIdCardNo())
                        .toList();
                StockDeductDTO dto = StockDeductDTO.builder()
                        .sessionId(body.getSessionId())
                        .categoryId(item.getCategoryId())
                        .qty(item.getAttendeeIds().size())
                        .userId(body.getUserId())
                        .orderNo(body.getOrderNo())
                        .idCards(cards)   // ← 关键：回补要删证件
                        .build();
                stockService.rollback(dto);           // 库存+回 / 限购-回 / 证件删 / 流水 RELEASED
            }
            throw e;
        }
    }

    @Override
    public void cancelTimeout(String orderNo) {
        Orders orders=getOne(Wrappers.lambdaQuery(Orders.class).eq(Orders::getOrderNo,orderNo));
        if (orders==null){
            log.warn("超时消息对应订单不存在（未落库）orderNo={}", orderNo);
            return;
        }
        if (!orders.getStatus().equals(OrderStatus.WAIT_PAY.getCode())){
            log.warn("该订单状态已发生改变,无需取消 orderNo={}",orderNo);
            return;
        }
        if (LocalDateTime.now().isBefore(orders.getExpireTime().plusSeconds(10))){
            return;
        }
        if(!paymentService.tryCloseTrade(orderNo)){
            return;
        }
        //加上部分事务,防止阿里云支付进入事务
        transactionTemplate.executeWithoutResult(transactionStatus -> {
            doCancel(orders);
        });

    }

    @Override
    public UserOrderDetailVO orderDetail(String orderNo) {
        // ① 主查询（按 orderNo；P3 异步下单只返回业务号）
        UserOrderDetailVO vo = orderMapper.selectUserOrderDetail(orderNo, BaseContext.getCurrentId());
        if (vo == null) {
            throw new BaseException("订单不存在");
        }
        vo.setStatusDesc(OrderStatus.of(vo.getStatus()).getDesc());
        Long orderId = vo.getOrderId();   // 后续明细/票查询用内部 id

        // ② 明细：平铺票位 → 按票档聚合
        List<OrderItem> orderItems = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
        if (orderItems.isEmpty()) {
            vo.setItems(List.of());
        } else {
            //得到票档map
            List<Long> categoryIds = orderItems.stream().map(OrderItem::getCategoryId).distinct().toList();

            List<TicketCategory> ticketCategories = ticketCategoryMapper.selectByIds(categoryIds);
            Map<Long, TicketCategory> categoryMap = ticketCategories.stream()
                    .collect(Collectors.toMap(TicketCategory::getId, c -> c));
            //按照票档分组成map
            Map<Long, List<OrderItem>> byCategory = orderItems.stream()
                    .collect(Collectors.groupingBy(OrderItem::getCategoryId));

            List<UserOrderItemVO> list1 = byCategory.entrySet().stream().map(entry -> {
                List<OrderItem> list = entry.getValue();
                TicketCategory category = categoryMap.get(entry.getKey());
                List<String> list2 = list.stream()
                        .map(i -> maskName(i.getAttendeeName()))
                        .toList();
                return UserOrderItemVO.builder()
                        .categoryName(category == null ? null : category.getName())
                        .unitPrice(list.getFirst().getUnitPrice())
                        .quantity(list.size())
                        .attendeeNames(list2)
                        .build();
            }).toList();
            vo.setItems(list1);
        }

        // ③ 票（未支付为空数组；出票后返回）
        List<Ticket> tickets = ticketMapper.selectList(
                new LambdaQueryWrapper<Ticket>().eq(Ticket::getOrderId, orderId));
        vo.setTickets(tickets.stream().map(t -> UserTicketVO.builder()
                .ticketNo(t.getTicketNo())
                .status(t.getStatus())
                .statusDesc(TicketStatus.of(t.getStatus()).getDesc())
                .pool(t.getPool())
                .poolDesc(StockPool.of(t.getPool()) == null ? null : StockPool.of(t.getPool()).getDesc())
                .build()).toList());

        return vo;
    }

    @Override
    public PageResult<MerchantOrderVO> merchantOrderPage(MerchantOrderPageQuery query) {
        Page<MerchantOrderVO> page = new Page<>(query.getPageNum(), query.getPageSize());
        orderMapper.selectMerchantOrderPage(page, BaseContext.getCurrentId(), query);
        page.getRecords().forEach(vo -> {
            vo.setStatusDesc(OrderStatus.of(vo.getStatus()).getDesc());
            vo.setBuyerNickname(maskNickname(vo.getBuyerNickname()));
        });
        return new PageResult<>((int) page.getTotal(), page.getRecords());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void doCancel(Orders order) {
        Long id = order.getId();
        String orderNo =order.getOrderNo();
        Boolean success=lambdaUpdate().set(Orders::getStatus,OrderStatus.CANCELLED.getCode())
                .eq(Orders::getId,id)
                .eq(Orders::getStatus,OrderStatus.WAIT_PAY.getCode())
                .update();
        if (!success){
            log.warn("取消失败 orderNo={} （状态已刷新或不存在）", orderNo);
            throw new BaseException("该订单状态已刷新或该订单不存在");
        }
        Long sessionId = order.getSessionId();
        List<CategoryCountVO> list=orderItemMapper.selectCount1(id);
        //用于票档集合,让一个票档只调用一次redis回补双池
        Set<Long> rolledBackCategories=new HashSet<>();
        for (CategoryCountVO categoryCountVO:list){
            // 按票来源池回补：1公开池 → cancelCount；2会员池 → cancelMemberCount
            int row=0;
            if (categoryCountVO.getPool() != null && categoryCountVO.getPool() == 2){
                row=stockMapper.cancelMemberCount(sessionId, categoryCountVO.getCategoryId(), categoryCountVO.getCnt());
            }else {
                row=stockMapper.cancelCount(sessionId, categoryCountVO.getCategoryId(), categoryCountVO.getCnt());
            }
            if (row == 0) {
                log.warn("库存回补失败 orderNo={} sessionId={} categoryId={} pool={} cnt={}",
                        orderNo, sessionId, categoryCountVO.getCategoryId(),
                        categoryCountVO.getPool(), categoryCountVO.getCnt());
                throw new BaseException("库存回补失败");
            }
            if (rolledBackCategories.add(categoryCountVO.getCategoryId())) {
                // 原来的 selectIdCards 和 stockService.rollback()
                List<String> cards = orderItemMapper.
                        selectIdCards(order.getId(), categoryCountVO.getCategoryId());  // 新增 SQL
                stockService.rollback(StockDeductDTO.builder()
                        .orderNo(order.getOrderNo()).categoryId(categoryCountVO.getCategoryId())
                        .sessionId(order.getSessionId())
                        .userId(order.getUserId()).idCards(cards)
                        .build());
            }
        }
        userCouponMapper.release(order.getId(),order.getUserId());
        log.info("订单取消 orderNo={} userId={} 库存已回补", orderNo, order.getUserId());
    }

    @Override
    public void exportMerchantOrders(MerchantOrderPageQuery query, HttpServletResponse response) throws IOException {
        Long merchantId=BaseContext.getCurrentId();
        List<MerchantOrderExportVO> list=orderMapper.selectMerchantOrderExport(merchantId,query);
        list.forEach(vo->{
            vo.setStatusDesc(OrderStatus.of(vo.getStatus()).getDesc());
        });
        // ① 响应头：Excel MIME + 附件 + 中文文件名
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode("订单报表.xlsx", StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName);

        EasyExcel.write(response.getOutputStream(), MerchantOrderExportVO.class).sheet("订单报表").doWrite(list);
    }

    /** 姓名脱敏：保留姓，其余变 *（张三 → 张*） */
    private String maskName(String name) {
        if (name == null || name.length() <= 1) {
            return name;
        }
        return name.charAt(0) + "*".repeat(name.length() - 1);
    }

    /** 昵称脱敏：保留首字 + ***（小星 → 小***） */
    private String maskNickname(String nickname) {
        if (nickname == null || nickname.isEmpty()) {
            return nickname;
        }
        return nickname.charAt(0) + "***";
    }

    /** 手机号脱敏：138****1234 */
    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    /** 订单号：yyyyMMddHHmmss + 6 位随机（uk_order_no 唯一索引兜底幂等） */
    private String generateOrderNo() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }
    private String generateTicketNo() {
        return "TK"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }


}
