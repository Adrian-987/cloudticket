package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.pojo.dto.StockDeductDTO;
import com.cloudticket.pojo.dto.StockFlowDTO;
import com.cloudticket.pojo.entity.SessionCategoryStock;

/**
 * 双池库存扣减（P3 秒杀核心）
 * <p>
 * 实现：Lua 原子脚本（限购 → 证件 → 池路由 → 扣减 → 流水）
 * 会员：先扣会员池，不足转公开池；普通：只能公开池（会员池专享）。
 */
public interface StockService extends IService<SessionCategoryStock> {

    int deduct(StockDeductDTO dto);

    /**
     * 读取某订单某票档的扣减流水（order.create 组消息 / rollback 回补用）
     *
     * @return 流水；不存在返回 null
     */
    StockFlowDTO flow(String orderNo, Long categoryId);

    /**
     * 回补（撤销预扣）：库存加回、限购减回、证件释放、流水标 RELEASED
     * <p>
     * 用于下单阶段"某票档扣失败 / 发消息失败"时撤销已扣成功的票档。
     * 池明细（memberQty/realQty）从流水读取，证件列表取 dto.idCards。
     *
     * @return 0 成功 / 1 流水不存在（已回补过或未扣）
     */
    int rollback(StockDeductDTO dto);
}
