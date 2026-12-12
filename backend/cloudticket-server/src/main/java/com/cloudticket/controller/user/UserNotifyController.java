package com.cloudticket.controller.user;

import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.NotifyPageQuery;
import com.cloudticket.pojo.vo.NotifyVO;
import com.cloudticket.service.NotifyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
public class UserNotifyController {

    @Autowired
    NotifyService notifyService;

    /** 消息列表（游标分页，query 参数绑定） */
    @GetMapping("/notify/page")
    public Result<CursorPageResult<NotifyVO>> page(NotifyPageQuery query) {
        return Result.success(notifyService.notifyPage(query));
    }

    @GetMapping("/notify/unread-count")
    public Result<Integer> unreadCount() {
        return Result.success(notifyService.unreadCount());
    }

    @PostMapping("/notify/{id}/read")
    public Result<Boolean> read(@PathVariable Long id) {
        return Result.success(notifyService.read(id));
    }

    @PostMapping("/notify/read-all")
    public Result<Boolean> markAll() {
        return Result.success(notifyService.markAll());
    }

    @DeleteMapping("/notify/{id}")
    public Result<Boolean> deleteById(@PathVariable Long id) {
        return Result.success(notifyService.deleteById(id));
    }

    @DeleteMapping("/notify/read-all")
    public Result<Boolean> deleteRead() {
        return Result.success(notifyService.deleteRead());
    }
}
