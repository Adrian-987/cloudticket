package com.cloudticket.task.test;

import com.cloudticket.pojo.dto.StockDeductDTO;
import com.cloudticket.pojo.dto.StockFlowDTO;
import com.cloudticket.service.StockService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 库存扣减/回补冒烟测试（仅当 ck.stock.smoke=true 时执行）
 * 验证：deduct → flow → rollback → flow(status=RELEASED)
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "ck.stock.smoke", havingValue = "true")
public class StockSmokeTestRunner implements CommandLineRunner {

    @Autowired
    private StockService stockService;

    @Override
    public void run(String... args) {
        String orderNo = "SMOKE_STOCK_001";
        StockDeductDTO dto = StockDeductDTO.builder()
                .sessionId(2001L)
                .categoryId(3005L)
                .qty(2)
                .userId(9999L)
                .vip(false)
                .limitPerUser(10)
                .idCards(List.of("SMOKE_ID_1", "SMOKE_ID_2"))
                .orderNo(orderNo)
                .saleEndTime(LocalDateTime.now().plusHours(1))
                .build();
        try {
            int c = stockService.deduct(dto);
            log.info("[冒烟] 扣减 code={}", c);

            StockFlowDTO before = stockService.flow(orderNo, 3005L);
            log.info("[冒烟] 扣减后流水 status={} qty={} realQty={} memberQty={}",
                    before == null ? "null" : before.getStatus(),
                    before == null ? "-" : before.getQty(),
                    before == null ? "-" : before.getRealQty(),
                    before == null ? "-" : before.getMemberQty());

            int r = stockService.rollback(dto);
            log.info("[冒烟] 回补 code={}", r);

            StockFlowDTO after = stockService.flow(orderNo, 3005L);
            log.info("[冒烟] 回补后流水 status={}", after == null ? "null" : after.getStatus());

            int r2 = stockService.rollback(dto);
            log.info("[冒烟] 重复回补 code={}（应为1，幂等）", r2);
        } catch (Exception e) {
            log.error("[冒烟] 库存扣减/回补测试失败", e);
        }
    }
}
