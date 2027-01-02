package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.mapper.StockMapper;
import com.cloudticket.pojo.dto.StockDeductDTO;
import com.cloudticket.pojo.dto.StockFlowDTO;
import com.cloudticket.pojo.entity.SessionCategoryStock;
import com.cloudticket.pojo.enums.StockFlowStatus;
import com.cloudticket.service.StockService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 双池库存扣减实现（Lua 原子脚本）
 */
@Slf4j
@Service
public class StockServiceImpl extends ServiceImpl<StockMapper, SessionCategoryStock>implements StockService {


    //通过静态代码块形式得到脚本信息并存入成员变量
    private static final RedisScript<Long> DEDUCT_SCRIPT;

    static {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("lua/stock_deduct.lua"));
        script.setResultType(Long.class);
        DEDUCT_SCRIPT = script;
    }

    private static final RedisScript<Long> ROLLBACK_SCRIPT;

    static {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("lua/stock_rollback.lua"));
        script.setResultType(Long.class);
        ROLLBACK_SCRIPT = script;
    }

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    //以票档为单位写入redis的库存和用户信息和流水
    @Override
    public int deduct(StockDeductDTO dto) {
        List<String> keys = List.of(
                CacheKey.STOCK_REAL + dto.getSessionId(),
                CacheKey.STOCK_MEMBER + dto.getSessionId(),
                CacheKey.LIMIT + dto.getSessionId(),
                CacheKey.IDCARD + dto.getSessionId(),
                CacheKey.ORDER_STOCK + dto.getOrderNo() + ":" + dto.getCategoryId());   // 每票档一条流水

        // 将停售时间转换为毫秒时间戳
        long saleEndMillis = dto.getSaleEndTime()
                .atZone(ZoneId.of("Asia/Shanghai"))
                .toInstant()
                .toEpochMilli();

        List<String> args = new ArrayList<>(7 + dto.getIdCards().size());
        args.add(String.valueOf(dto.getCategoryId()));
        args.add(String.valueOf(dto.getQty()));
        args.add(String.valueOf(dto.getUserId()));
        args.add(Boolean.TRUE.equals(dto.getVip()) ? "1" : "0");
        args.add(String.valueOf(dto.getLimitPerUser()));
        args.add(String.valueOf(dto.getSessionId()));
        args.add(String.valueOf(System.currentTimeMillis()));
        args.add(String.valueOf(saleEndMillis));
        args.addAll(dto.getIdCards());

        //执行脚本
        Long result = stringRedisTemplate.execute(DEDUCT_SCRIPT, keys, args.toArray());
        int code = result == null ? -1 : result.intValue();
        if (code == 0) {
            log.info("库存扣减成功 sessionId={} categoryId={} qty={} userId={} vip={} orderNo={}",
                    dto.getSessionId(), dto.getCategoryId(), dto.getQty(), dto.getUserId(),
                    dto.getVip(), dto.getOrderNo());
        } else {
            log.warn("库存扣减失败 sessionId={} categoryId={} qty={} userId={} code={}",
                    dto.getSessionId(), dto.getCategoryId(), dto.getQty(), dto.getUserId(), code);
        }
        return code;
    }


    @Override
    public StockFlowDTO flow(String orderNo, Long categoryId) {
        Map<Object, Object> map = stringRedisTemplate.opsForHash()
                .entries(CacheKey.ORDER_STOCK + orderNo + ":" + categoryId);
        if (map == null || map.isEmpty()) {
            return null;
        }
        return StockFlowDTO.builder()
                .sessionId(toLong(map.get("sessionId")))
                .categoryId(toLong(map.get("categoryId")))
                .qty(toInt(map.get("qty")))
                .memberQty(toInt(map.get("memberQty")))
                .realQty(toInt(map.get("realQty")))
                .userId(toLong(map.get("userId")))
                .status(map.get("status") == null ? null : map.get("status").toString())
                .idCards(map.get("idCards") == null ? null : map.get("idCards").toString())
                .build();
    }

    //用于部分票档扣减失败或者消费投递失败的回滚
    //以票档为单位,反向加回数据,修改流水状态
    @Override
    public int rollback(StockDeductDTO dto) {
        StockFlowDTO flow = flow(dto.getOrderNo(), dto.getCategoryId());
        if (flow == null) {
            log.warn("回补跳过：流水不存在 orderNo={} categoryId={}", dto.getOrderNo(), dto.getCategoryId());
            return 1;
        }
        if (StockFlowStatus.RELEASED.name().equals(flow.getStatus())) {
            log.info("回补跳过：已释放 orderNo={} categoryId={}", dto.getOrderNo(), dto.getCategoryId());
            return 1;   // 幂等：已回补过
        }
        List<String> keys = List.of(
                CacheKey.STOCK_REAL + dto.getSessionId(),
                CacheKey.STOCK_MEMBER + dto.getSessionId(),
                CacheKey.LIMIT + dto.getSessionId(),
                CacheKey.IDCARD + dto.getSessionId(),
                CacheKey.ORDER_STOCK + dto.getOrderNo() + ":" + dto.getCategoryId());

        List<String> args = new ArrayList<>();
        args.add(String.valueOf(dto.getCategoryId()));
        args.add(String.valueOf(flow.getQty()));
        args.add(String.valueOf(dto.getUserId()));
        args.add(String.valueOf(flow.getMemberQty() == null ? 0 : flow.getMemberQty()));
        args.add(String.valueOf(flow.getRealQty() == null ? 0 : flow.getRealQty()));
        // 证件：优先用入参（下单失败回补），为空则从流水兜底（对账回补）
        List<String> cards = dto.getIdCards();
        if (cards == null || cards.isEmpty()) {
            cards = (flow.getIdCards() == null || flow.getIdCards().isBlank())
                    ? List.of() : List.of(flow.getIdCards().split(","));
        }
        args.addAll(cards);

        Long result = stringRedisTemplate.execute(ROLLBACK_SCRIPT, keys, args.toArray());
        int code = (result == null ? -1 : result.intValue());
        log.info("库存回补 orderNo={} categoryId={} qty={} memberQty={} realQty={} code={}",
                dto.getOrderNo(), dto.getCategoryId(), flow.getQty(),
                flow.getMemberQty(), flow.getRealQty(), code);
        return code;
    }

    private static Long toLong(Object v) {
        return v == null ? null : Long.valueOf(v.toString());
    }

    private static Integer toInt(Object v) {
        return v == null ? null : Integer.valueOf(v.toString());
    }
}
