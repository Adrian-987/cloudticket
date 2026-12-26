package com.cloudticket.controller.user;

import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.PostCreateDTO;
import com.cloudticket.pojo.dto.UserPostPageQuery;
import com.cloudticket.pojo.vo.UserPostDetailVO;
import com.cloudticket.pojo.vo.UserPostHotVO;
import com.cloudticket.pojo.vo.UserPostVO;
import com.cloudticket.service.PostService;
import jakarta.annotation.PostConstruct;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/user")
public class UserPostController {

    @Autowired
    PostService postService;

    @PostMapping("/posts")
    public Result<Long> createPost(@RequestBody PostCreateDTO postCreateDTO){
        Long id=postService.createPost(postCreateDTO);
        return Result.success(id);
    }

    @GetMapping("/posts/page")
    public Result<CursorPageResult<UserPostVO>> postsPage( UserPostPageQuery userPostPageQuery){
        CursorPageResult<UserPostVO> pageResult=postService.postsPage(userPostPageQuery);
        return Result.success(pageResult);
    }

    @GetMapping("/posts/{id}")
    public Result<UserPostDetailVO> postDetail(@PathVariable Long id){
        UserPostDetailVO vo=postService.postDetail(id);
        return Result.success(vo);
    }

    @GetMapping("/posts/mine/page")
    public Result<CursorPageResult<UserPostVO>> postMinePage( UserPostPageQuery userPostPageQuery){
        CursorPageResult<UserPostVO> cursorPageResult=postService.postMinePage(userPostPageQuery);
        return Result.success(cursorPageResult);
    }
    @DeleteMapping("/posts/{id}")
    public Result postDelete(@PathVariable Long id){
        postService.postDelete(id);
        return Result.success();
    }

    @GetMapping("/posts/hot")
    public Result<List<UserPostHotVO>> postHot(@RequestParam(required = false, defaultValue = "10") Integer limit){
        List<UserPostHotVO> list=postService.postHot(limit);
        return Result.success(list);
    }

    @PostMapping("/posts/{id}/like")
    public Result postsLike(@PathVariable Long id){
        postService.postLike(id);
        return Result.success();
    }

    @DeleteMapping("/posts/{id}/like")
    public Result postUNLike(@PathVariable Long id){
        postService.unLike(id);
        return Result.success();
    }
}
