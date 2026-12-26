package com.cloudticket.controller.user;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.CommentCreateDTO;
import com.cloudticket.pojo.dto.UserCommentPageQuery;
import com.cloudticket.pojo.vo.UserCommentReplyVO;
import com.cloudticket.pojo.vo.UserCommentVO;
import com.cloudticket.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/user")
public class UserCommentController {

    @Autowired
    CommentService commentService;

    @PostMapping("/shows/{showId}/comments")
    public Result<Long> createComments(@RequestBody @Valid CommentCreateDTO commentCreateDTO, @PathVariable Long showId){
        Long id=commentService.createComment(commentCreateDTO,showId);
        return Result.success(id);
    }

    @GetMapping("/shows/{showId}/comments")
    public Result<CursorPageResult<UserCommentVO>> commentPage(UserCommentPageQuery query, @PathVariable Long showId){
        CursorPageResult<UserCommentVO> list=commentService.commentPage(query,showId);
        return Result.success(list);
    }

    @PostMapping("/comments/{rootId}/replies")
    public Result<Long> commentReply(@PathVariable Long rootId,@RequestBody CommentCreateDTO dto){
        Long id=commentService.commentReply(rootId,dto);
        return Result.success(id);
    }

    @GetMapping("/comments/{rootId}/replies")
    public Result<CursorPageResult<UserCommentReplyVO>> replyPage(@PathVariable Long rootId,UserCommentPageQuery query){
        CursorPageResult<UserCommentReplyVO> pageResult=commentService.replyPage(rootId,query);
        return Result.success(pageResult);
    }

    @DeleteMapping("/comments/{id}")
    public Result<Void> commentDelete(@PathVariable Long id){
        commentService.commentDelete(id);
        return Result.success();
    }
}
