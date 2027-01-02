package com.cloudticket.task;

import com.cloudticket.mapper.OrderMapper;
import com.cloudticket.mapper.SessionMapper;
import com.cloudticket.mapper.ShowInfoMapper;
import com.cloudticket.mapper.TicketMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Component
@Slf4j
public class ShowStatusTask {

    @Autowired
    ShowInfoMapper showMapper;

    @Autowired
    SessionMapper sessionMapper;

    @Autowired
    SessionStockLoader sessionStockLoader;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    TicketMapper ticketMapper;

    @Scheduled(cron = "0 * * * * ?")
    public void flowStatus(){
        try {
            int loaded = 0, cleared = 0, failed = 0;
            Long firstFailedId = null;
            Exception firstFailure = null;
            List<Long> sids = sessionMapper.selectIdsNeedStock();
            for (Long sid : sids) {
                if (sessionStockLoader.loadIfNeeded(sid)) {
                    loaded++;
                }
            }
            for (Long sid : sessionMapper.selectIdsToClean()) {
                try {
                    if (sessionStockLoader.clearIfPresent(sid)) {
                        cleared++;
                    }
                } catch (Exception e) {
                    // 单场清理失败不影响后续场次，整轮只记录首个异常。
                    failed++;
                    if (firstFailure == null) {
                        firstFailedId = sid;
                        firstFailure = e;
                    }
                }
            }
            int s1 = sessionMapper.startSale();    // 场次 0→1
            int s2 =0,z1=0;
            List<Long> ids=sessionMapper.selectIdsByEnd();
            for (Long sessionId:ids){
                try {
                    Boolean success=transactionTemplate.execute(status -> {
                        int count=sessionMapper.endSession(sessionId);
                        if (count==0){
                            return false;
                        }
                        orderMapper.finishBySessionId(sessionId);
                        ticketMapper.voidBySessionId(sessionId);
                        return true;
                    });
                    if (Boolean.TRUE.equals(success)){
                        s2++;
                    }
                } catch (Exception e) {
                    z1++;
                }
            }
            int i1 = showMapper.startSale();       // 演出 3→4
            int i2 = showMapper.endShow();         // 演出 4→5
            String summary = "场次库存巡检：扫描在售%d场，新增装载%d场，实际清理%d场"
                    .formatted(sids.size(), loaded, cleared);
            if (s1 + s2 + i1 + i2 > 0) {
                summary += "；场次开售%d、结束%d，演出开售%d、结束%d".formatted(s1, s2, i1, i2);
            }
            if (firstFailure == null) {
                log.info(summary);
            } else {
                log.error("{}；清理失败{}场，首个失败场次 sessionId={}", summary, failed, firstFailedId, firstFailure);
            }
            if (z1>0){
                log.warn("演出结束,清理数据失败数:{}",z1);
            }
        } catch (Exception e) {
            log.error("状态流转任务失败", e);   // 吞掉异常，不影响下一次调度
        }
    }
}
