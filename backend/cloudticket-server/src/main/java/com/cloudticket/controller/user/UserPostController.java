package com.cloudticket.controller.user;

import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.PostCreateDTO;
import com.cloudticket.pojo.dto.UserPostPageQuery;
import com.cloudticket.pojo.vo.UserPostDetailVO;
import com.cloudticket.pojo.vo.UserPostVO;
import com.cloudticket.service.PostService;
import jakarta.annotation.PostConstruct;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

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
}
