package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.pojo.dto.NotifyPageQuery;
import com.cloudticket.pojo.entity.Notify;
import com.cloudticket.pojo.vo.NotifyVO;

public interface NotifyService extends IService<Notify> {
    CursorPageResult<NotifyVO> notifyPage(NotifyPageQuery notifyPageQuery);

    Integer unreadCount();

    Boolean read(Long id);

    Boolean markAll();

    Boolean deleteById(Long id);

    Boolean deleteRead();
}
