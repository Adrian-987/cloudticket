package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.mapper.StockMapper;
import com.cloudticket.pojo.dto.StockDeductDTO;
import com.cloudticket.pojo.entity.SessionCategoryStock;
import com.cloudticket.service.StockService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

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

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public int deduct(StockDeductDTO dto) {
        List<String> keys = List.of(
                CacheKey.STOCK_REAL + dto.getSessionId(),
                CacheKey.STOCK_MEMBER + dto.getSessionId(),
                CacheKey.LIMIT + dto.getSessionId(),
                CacheKey.IDCARD + dto.getSessionId(),
                CacheKey.ORDER_STOCK + dto.getOrderNo());

        List<String> args = new ArrayList<>(7 + dto.getIdCards().size());
        args.add(String.valueOf(dto.getCategoryId()));
        args.add(String.valueOf(dto.getQty()));
        args.add(String.valueOf(dto.getUserId()));
        args.add(Boolean.TRUE.equals(dto.getVip()) ? "1" : "0");
        args.add(String.valueOf(dto.getLimitPerUser()));
        args.add(String.valueOf(dto.getSessionId()));
        args.add(String.valueOf(System.currentTimeMillis()));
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
}
