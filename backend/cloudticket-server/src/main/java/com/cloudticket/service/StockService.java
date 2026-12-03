package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.pojo.dto.StockDeductDTO;
import com.cloudticket.pojo.entity.SessionCategoryStock;

/**
 * 双池库存扣减（P3 秒杀核心）
 * <p>
 * 实现：Lua 原子脚本（限购 → 证件 → 池路由 → 扣减 → 流水）
 * 会员：先扣会员池，不足转公开池；普通：只能公开池（会员池专享）。
 */
public interface StockService extends IService<SessionCategoryStock> {

    int deduct(StockDeductDTO dto);
}
