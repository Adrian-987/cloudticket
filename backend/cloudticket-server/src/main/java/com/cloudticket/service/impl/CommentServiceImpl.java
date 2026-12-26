package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.mapper.CommentMapper;
import com.cloudticket.mapper.OrderMapper;
import com.cloudticket.mapper.ShowInfoMapper;
import com.cloudticket.pojo.dto.CommentCreateDTO;
import com.cloudticket.pojo.dto.UserCommentPageQuery;
import com.cloudticket.pojo.entity.Comment;
import com.cloudticket.pojo.entity.Orders;
import com.cloudticket.pojo.entity.ShowInfo;
import com.cloudticket.pojo.vo.UserCommentReplyVO;
import com.cloudticket.pojo.vo.UserCommentVO;
import com.cloudticket.service.CommentService;
import com.cloudticket.util.SensitiveWordFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Service
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment>implements CommentService {

    private static final Integer COMMENT_LIMIT=500;

    @Autowired
    CommentMapper commentMapper;

    @Autowired
    SensitiveWordFilter sensitiveWordFilter;

    @Autowired
    ShowInfoMapper showInfoMapper;

    @Autowired
    OrderMapper orderMapper;

    @Override
    public Long createComment(CommentCreateDTO commentCreateDTO, Long showId) {
        Long userId= BaseContext.getCurrentId();
        ShowInfo showInfo = showInfoMapper.selectById(showId);
        if (showInfo==null){
            throw new BaseException("该演出不存在");
        }
        Long count=orderMapper.selectCount(Wrappers.lambdaQuery(Orders.class)
                .eq(Orders::getShowId,showId)
                .eq(Orders::getUserId,userId)
                .in(Orders::getStatus, List.of(1, 2, 3, 4)))
                ;
        if (count<=0){
            throw new BaseException("仅限购买过该演出的用户评论");
        }
        String  comment=commentCreateDTO.getContent();
        if (comment==null||comment.trim().isEmpty()){
            throw new BaseException("评论内容不能为空");
        }
        comment=comment.trim();
        if (comment.length()>COMMENT_LIMIT){
            throw new BaseException("评论内容不能超过500字");
        }
        comment=sensitiveWordFilter.filter(comment);
        Comment comment1=Comment.builder()
                .showId(showId)
                .userId(userId)
                .rootId(0L)
                .content(comment).replyCount(0)
                .isDeleted(0).build();
        save(comment1);
        return comment1.getId();
    }

    @Override
    public CursorPageResult<UserCommentVO> commentPage(UserCommentPageQuery query,Long showId) {
        Integer limit=query.getLimit()==null?10:Math.clamp(query.getLimit(),1,50);
        List<UserCommentVO> list=commentMapper.commentPage(showId,query.getCursor(),limit+1);
        Boolean hasMore= list.size() > limit;
        String nextCursor = null;
        if (hasMore){
            list=list.subList(0,limit);
             nextCursor=list.get(limit-1).getCommentId().toString();
        }
        for (UserCommentVO vo:list){
            vo.setReplies(commentMapper.selectReplies(vo.getCommentId(), null, 2));
        }
        return new CursorPageResult<>(list,nextCursor,hasMore);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long commentReply(Long rootId, CommentCreateDTO dto) {
        Long userId=BaseContext.getCurrentId();
        Comment comment = getById(rootId);
        if (comment == null
                || Integer.valueOf(1).equals(comment.getIsDeleted())
                || !Long.valueOf(0L).equals(comment.getRootId())) {
            throw new BaseException("评论不存在");
        }
        Long count=orderMapper.selectCount(Wrappers.lambdaQuery(Orders.class)
                .eq(Orders::getShowId,comment.getShowId())
                .eq(Orders::getUserId,userId)
                .in(Orders::getStatus,List.of(1, 2, 3, 4)));
        if (count<=0){
            throw new BaseException("仅限购买过该演出的用户评论");
        }
        String  context=dto.getContent();
        if (context==null||context.trim().isEmpty()){
            throw new BaseException("评论内容不能为空");
        }
        context=context.trim();
        if (context.length()>COMMENT_LIMIT){
            throw new BaseException("评论内容不能超过500字");
        }
        context=sensitiveWordFilter.filter(context);
        Comment comment1=Comment.builder()
                .showId(comment.getShowId())
                .userId(userId)
                .rootId(comment.getId())
                .content(context)
                .replyCount(0).isDeleted(0)
                .build();
        save(comment1);
        Boolean success=lambdaUpdate()
                .eq(Comment::getId,rootId)
                .eq(Comment::getIsDeleted,0)
                .eq(Comment::getRootId,0L)
                .setSql("reply_count = reply_count + 1").update();
        if (!success){
            throw new BaseException("评论不存在");
        }
        return comment1.getId();
    }

    @Override
    public CursorPageResult<UserCommentReplyVO> replyPage(Long rootId, UserCommentPageQuery query) {
        Integer limit=query.getLimit()==null?10:Math.clamp(query.getLimit(),1,50);
        Comment comment = getById(rootId);
        if (comment == null
                || Integer.valueOf(1).equals(comment.getIsDeleted())
                || !Long.valueOf(0L).equals(comment.getRootId())) {
            throw new BaseException("评论不存在");
        }
        List<UserCommentReplyVO> list = commentMapper.selectReplies(rootId, query.getCursor(), limit + 1);
        Boolean hasMore=list.size()>limit;
        String nextCursor = null;
        if (hasMore){
            list=list.subList(0,limit);
            nextCursor=list.get(limit-1).getReplyId().toString();
        }
        return new CursorPageResult<>(list,nextCursor,hasMore);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void commentDelete(Long id) {
        Long userId = BaseContext.getCurrentId();
        Comment comment = getById(id);
        if (comment == null || Integer.valueOf(1).equals(comment.getIsDeleted())) {
            throw new BaseException("评论不存在");
        }
        if (!comment.getUserId().equals(userId)) {
            throw new BaseException("无权删除该评论");
        }
        boolean updated = lambdaUpdate()
                .eq(Comment::getId, id)
                .eq(Comment::getUserId, userId)
                .eq(Comment::getIsDeleted, 0)
                .set(Comment::getIsDeleted, 1)
                .update();
        if (!updated) {
            throw new BaseException("评论不存在");
        }
        if (!Long.valueOf(0L).equals(comment.getRootId())) {
            // 删除的是回复：一级评论回复数 -1（一级评论若已删则更新 0 行，忽略）
            lambdaUpdate()
                    .eq(Comment::getId, comment.getRootId())
                    .setSql("reply_count = GREATEST(reply_count - 1, 0)")
                    .update();
        }
    }
}
