package com.cloudticket.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cloudticket.mapper.RemindMapper;
import com.cloudticket.mapper.ShowInfoMapper;
import com.cloudticket.pojo.entity.Notify;
import com.cloudticket.pojo.entity.Remind;
import com.cloudticket.pojo.entity.ShowInfo;
import com.cloudticket.pojo.enums.NotifyType;
import com.cloudticket.service.NotifyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
public class RemindTask {
    @Autowired
    RemindMapper remindMapper;
    @Autowired
    ShowInfoMapper showInfoMapper;
    @Autowired
    NotifyService notifyService;

    @Scheduled(fixedDelay = 60_000)
    public void scanAndNotify() {
        List<Remind> list = remindMapper.selectList(new LambdaQueryWrapper<Remind>()
                .eq(Remind::getStatus, 0)
                .le(Remind::getRemindTime, LocalDateTime.now())
                .last("LIMIT 200"));
        if (list.isEmpty()) return;

        for (Remind r : list) {
            ShowInfo show = showInfoMapper.selectById(r.getShowId());
            String title = show != null ? show.getTitle() : "未知演出";
            // 写站内信（bizNo=showId；notify 唯一键 user_id+biz_no+type 兜底防重复）
            try {
                notifyService.save(Notify.builder()
                        .userId(r.getUserId())
                        .type(NotifyType.OPEN_SALE.getCode())
                        .title("《" + title + "》已开售")
                        .content("您预约的演出已开售，快去抢票吧")
                        .bizNo(String.valueOf(r.getShowId()))
                        .isRead(0)
                        .build());
            } catch (DuplicateKeyException e) {
                // 幂等命中：该提醒此前已写入 → 视为成功，继续标记已发
                log.info("开售提醒已存在，跳过重复写入 showId={} userId={}", r.getShowId(), r.getUserId());
            } catch (Exception e) {
                // 其它失败：不标记已发，下一轮重试
                log.error("开售提醒写入失败 showId={} userId={}", r.getShowId(), r.getUserId(), e);
                continue;
            }
            // CAS 标记已发（多实例同时扫也只成功一次）
            remindMapper.update(null, new LambdaUpdateWrapper<Remind>()
                    .eq(Remind::getId, r.getId())
                    .eq(Remind::getStatus, 0)
                    .set(Remind::getStatus, 1));
        }
        log.info("开售提醒扫描完成 处理 {} 条", list.size());
    }
}
