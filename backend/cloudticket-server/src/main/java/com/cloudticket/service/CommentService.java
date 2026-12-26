package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.pojo.dto.CommentCreateDTO;
import com.cloudticket.pojo.dto.UserCommentPageQuery;
import com.cloudticket.pojo.entity.Comment;
import com.cloudticket.pojo.vo.UserCommentReplyVO;
import com.cloudticket.pojo.vo.UserCommentVO;
import jakarta.validation.Valid;

import java.util.List;

public interface CommentService extends IService<Comment> {
    Long createComment(@Valid CommentCreateDTO commentCreateDTO, Long showId);

    CursorPageResult<UserCommentVO> commentPage(UserCommentPageQuery query,Long showId);

    Long commentReply(Long rootId, CommentCreateDTO dto);

    CursorPageResult<UserCommentReplyVO> replyPage(Long rootId, UserCommentPageQuery query);

    void commentDelete(Long id);
}
