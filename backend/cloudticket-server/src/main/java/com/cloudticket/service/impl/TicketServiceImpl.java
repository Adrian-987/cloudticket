package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.hutool.core.util.StrUtil;
import com.cloudticket.annotation.Audit;
import com.cloudticket.common.constant.AuditConstant;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.common.util.TicketCodeUtil;
import com.cloudticket.config.TicketCodeProperties;
import com.cloudticket.mapper.RefundMapper;
import com.cloudticket.mapper.TicketMapper;
import com.cloudticket.pojo.dto.TicketCheckDTO;
import com.cloudticket.pojo.dto.MerchantTicketPageQuery;
import com.cloudticket.pojo.dto.UserTicketPageQuery;
import com.cloudticket.pojo.entity.Refund;
import com.cloudticket.pojo.entity.Ticket;
import com.cloudticket.pojo.enums.RefundStatus;
import com.cloudticket.pojo.enums.StockPool;
import com.cloudticket.pojo.enums.TicketStatus;
import com.cloudticket.pojo.vo.*;
import com.cloudticket.service.TicketService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class TicketServiceImpl extends ServiceImpl<TicketMapper, Ticket> implements TicketService {

    @Autowired
    TicketMapper ticketMapper;

    @Autowired
    TicketCodeProperties ticketCodeProperties;

    @Autowired
    RefundMapper refundMapper;

    @Override
    public PageResult<UserTicketPageVO> ticketUserPage(UserTicketPageQuery userTicketPageQuery) {
        Page<UserTicketPageVO> page = new Page<>(userTicketPageQuery.getPageNum(), userTicketPageQuery.getPageSize());
        baseMapper.selectUserTicketPage(page, BaseContext.getCurrentId(), userTicketPageQuery.getStatus());
        page.getRecords().forEach(vo -> {
            vo.setStatusDesc(TicketStatus.of(vo.getStatus()).getDesc());
            vo.setPoolDesc(StockPool.of(vo.getPool()) == null ? null : StockPool.of(vo.getPool()).getDesc());
            // 票码现算（P1 静态签名；P4 换动态串，此处契约不变）
            vo.setTicketCode(TicketCodeUtil.sign(vo.getTicketNo(), ticketCodeProperties.getSecret()));
        });
        return new PageResult<>((int) page.getTotal(), page.getRecords());
    }

    @Override
    @Audit(action = AuditConstant.TICKET_VERIFY,
            targetType = AuditConstant.TARGET_TICKET,
            operatorType = AuditConstant.OPERATOR_MERCHANT)//审计字段
    public TicketCheckVO ticketCheck(TicketCheckDTO ticketCheckDTO) {
        //1.校验票码非空
        if (StrUtil.isBlank(ticketCheckDTO.getTicketCode())){
            throw new BaseException("请输入票码");
        }
        //2.验签：凭证串 → 裸票号（防伪造：无密钥算不出签名；防篡改：改票号即失败）
        String ticketNo = TicketCodeUtil.verifyDynamic(ticketCheckDTO.getTicketCode(),ticketCodeProperties.getSecret());
        if (ticketNo == null && !ticketCheckDTO.getTicketCode().contains(".")) {
            ticketNo =ticketCheckDTO.getTicketCode();                                             // 纯票号（手输兜底）
        }
        if (ticketNo == null) {
            throw new BaseException("票码无效");
        }
        CheckinResultBO checkinResultBO=ticketMapper.selectByNO(ticketNo);
        //2.校验数据是够存在
        if (checkinResultBO==null){
            throw new BaseException("该票号不存在,请核对后再次尝试");
        }
        //3.校验主办方
        if(!checkinResultBO.getMerchantId().equals(BaseContext.getCurrentId())){
            throw new BaseException("该票的演出不属于本主办方");
        }
        //4.校验核销时间
        LocalDateTime now = LocalDateTime.now();
        //得到可销售时间
        LocalDateTime start = checkinResultBO
                .getSessionTime().minusHours(2);

        LocalDateTime end = checkinResultBO
                .getSessionEndTime();

        if (now.isBefore(start)) {
            throw new BaseException("尚未到达核销时间");
        }

        if (!now.isBefore(end)) {
            throw new BaseException("演出已结束");
        }
        //5.校验票状态（先给具体原因，再统一兜底）
        Integer status = checkinResultBO.getStatus();
        if (status == TicketStatus.CHECKED.getCode()) {
            throw new BaseException("该票已核销");
        }
        if (status == TicketStatus.REFUNDED.getCode()) {
            throw new BaseException("该票已退款");
        }
        if (status == TicketStatus.VOID.getCode()) {
            throw new BaseException("该票已作废");
        }
        if (status != TicketStatus.VALID.getCode()) {
            throw new BaseException("该票状态不可核销");
        }
        Long count = refundMapper.selectCount(Wrappers.lambdaQuery(Refund.class)
                .eq(Refund::getOrderId, checkinResultBO.getOrderId())
                .in(Refund::getStatus,
                        RefundStatus.WAIT_AUDIT.getCode(),
                        RefundStatus.REFUNDING.getCode(),
                        RefundStatus.REFUND_FAILED.getCode()));
        if (count>0){
            throw new BaseException("当前订单处于退款中,不可核销");
        }
        LocalDateTime time = LocalDateTime.now();
        Boolean ok =lambdaUpdate().set(Ticket::getCheckTime,time)
                .set(Ticket::getStatus,TicketStatus.CHECKED.getCode())
                .eq(Ticket::getStatus,TicketStatus.VALID.getCode())
                .eq(Ticket::getTicketNo,ticketNo).update();
        if (!ok){
            throw new BaseException("该票状态不可核销,请重新尝试");
        }
        TicketCheckVO ticketCheckVO=new TicketCheckVO();
        BeanUtils.copyProperties(checkinResultBO,ticketCheckVO);
        ticketCheckVO.setId(checkinResultBO.getTicketId());
        return ticketCheckVO;
    }

    @Override
    public PageResult<MerchantTicketPageVO> ticketMerchantPage(MerchantTicketPageQuery ticketMerchantPageQuery) {
        Page<MerchantTicketPageVO> page = new Page<>(ticketMerchantPageQuery.getPageNum(), ticketMerchantPageQuery.getPageSize());
        List<MerchantTicketPageVO> rows = ticketMapper.ticketMerchantPage(page,
                ticketMerchantPageQuery.getSessionId(), BaseContext.getCurrentId());
        return new PageResult<>((int) page.getTotal(), rows);
    }

    @Override
    public TicketCodeVO ticketCode(String ticketNo) {
        Long userId=BaseContext.getCurrentId();
        Ticket ticket = ticketMapper.selectOne(Wrappers.lambdaQuery(Ticket.class).eq(Ticket::getTicketNo, ticketNo));
        if (ticket==null|| !Objects.equals(ticket.getUserId(), userId)){
            throw new BaseException("该票不存在");
        }
        if(ticket.getStatus()!=TicketStatus.VALID.getCode()){
            throw new BaseException("该票已退款或已核销,无法生成二维码");
        }
        Long window=TicketCodeUtil.currentWindow();
        String fullCode = TicketCodeUtil.signDynamic(ticketNo, ticketCodeProperties.getSecret(), window);
        // VO 的 sign 只要 mac 那一段（ticketNo.window.mac → 取最后一段）
        String sign = fullCode.substring(fullCode.lastIndexOf(".") + 1);
        LocalDateTime expireAt=LocalDateTime.now().plusSeconds(30-(System.currentTimeMillis()/1000%30));
        return TicketCodeVO.builder()
                .ticketNo(ticketNo).window(window).sign(sign).expireAt(expireAt).build();
    }
}
