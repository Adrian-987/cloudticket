package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.mapper.NotifyMapper;
import com.cloudticket.pojo.dto.NotifyPageQuery;
import com.cloudticket.pojo.entity.Notify;
import com.cloudticket.pojo.enums.NotifyType;
import com.cloudticket.pojo.vo.NotifyVO;
import com.cloudticket.service.NotifyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class NotifyServiceImpl extends ServiceImpl<NotifyMapper, Notify>implements NotifyService {


    @Override
    public CursorPageResult<NotifyVO> notifyPage(NotifyPageQuery query) {
        Long userId= BaseContext.getCurrentId();
        int limit = query.getLimit() == null ? 10 : Math.min(query.getLimit(), 50);
        LambdaQueryWrapper<Notify> w = new LambdaQueryWrapper<Notify>()
                .eq(Notify::getUserId, userId)
                .eq(query.getIsRead() != null, Notify::getIsRead, query.getIsRead())
                .eq(query.getType() != null, Notify::getType, query.getType())
                .lt(query.getCursor() != null, Notify::getId, query.getCursor())
                .orderByDesc(Notify::getId)
                .last("LIMIT " + (limit+ 1));
        List<Notify> list = list(w);
        boolean hasMore = false;
        if (list.size() > limit) {
            hasMore = true;
            list = list.subList(0, limit);
        }
        List<NotifyVO> rows = list.stream().map(n -> {
            NotifyVO notifyVO=new NotifyVO();
            BeanUtils.copyProperties(n,notifyVO);
            notifyVO.setTypeDesc(NotifyType.fromCode(n.getType()).getDesc());
            return notifyVO;
        }).toList();
        String nextCursor = hasMore ? String.valueOf(rows.get(rows.size() - 1).getId()) : null;
        return CursorPageResult.<NotifyVO>builder()
                .rows(rows)
                .nextCursor(nextCursor)
                .hasMore(hasMore)
                .build();
    }

    @Override
    public Integer unreadCount() {
        Long userId=BaseContext.getCurrentId();
        return (int) count(new LambdaQueryWrapper<Notify>()
                .eq(Notify::getUserId,userId)
                .eq(Notify::getIsRead,0));

    }

    @Override
    public Boolean read(Long id) {
        Long userId = BaseContext.getCurrentId();
        // 先校验消息归属（存在即成功，保证重复标记幂等）
        boolean exists = count(new LambdaQueryWrapper<Notify>()
                .eq(Notify::getId, id)
                .eq(Notify::getUserId, userId)) > 0;
        if (!exists) {
            throw new BaseException("该消息不存在");    // 失败抛异常（Controller 只做 Result.success()）
        }
        update(new LambdaUpdateWrapper<Notify>()
                .eq(Notify::getId, id)
                .eq(Notify::getUserId, userId)
                .set(Notify::getIsRead, 1));
        return true;
    }

    @Override
    public Boolean markAll() {
        Long userId=BaseContext.getCurrentId();
        LambdaUpdateWrapper<Notify> wrapper= Wrappers.lambdaUpdate();
        wrapper.eq(Notify::getUserId,userId)
                .eq(Notify::getIsRead,0)
                .set(Notify::getIsRead,1);
        update(wrapper);
        return true;
    }

    @Override
    public Boolean deleteById(Long id) {
        Long userId = BaseContext.getCurrentId();
        boolean ok = remove(Wrappers.lambdaQuery(Notify.class).eq(Notify::getId, id)
                .eq(Notify::getUserId, userId));
        if (!ok) {
            throw new BaseException("该消息不存在");
        }
        return true;
    }

    @Override
    public Boolean deleteRead() {
        Long userId = BaseContext.getCurrentId();
        Long count = count(Wrappers.lambdaQuery(Notify.class)
                .eq(Notify::getUserId, userId)
                .eq(Notify::getIsRead, 1));
        remove(Wrappers.lambdaQuery(Notify.class)
                .eq(Notify::getUserId, userId)
                .eq(Notify::getIsRead, 1));
        return true;
    }


}
