package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.pojo.dto.PostCreateDTO;
import com.cloudticket.pojo.dto.UserPostPageQuery;
import com.cloudticket.pojo.entity.Post;
import com.cloudticket.pojo.vo.UserPostDetailVO;
import com.cloudticket.pojo.vo.UserPostHotVO;
import com.cloudticket.pojo.vo.UserPostVO;
import jakarta.validation.Valid;

import java.util.List;

public interface PostService extends IService<Post> {
    Long createPost(PostCreateDTO postCreateDTO);

    CursorPageResult<UserPostVO> postsPage(@Valid UserPostPageQuery userPostPageQuery);

    UserPostDetailVO postDetail(Long id);

    CursorPageResult<UserPostVO> postMinePage(UserPostPageQuery userPostPageQuery);

    void postDelete(Long id);

    List<UserPostHotVO> postHot(Integer limit);

    void postLike(Long id);

    void unLike(Long id);
}
