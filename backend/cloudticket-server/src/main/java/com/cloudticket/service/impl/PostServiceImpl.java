package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.mapper.PostMapper;
import com.cloudticket.pojo.dto.PostCreateDTO;
import com.cloudticket.pojo.dto.UserPostPageQuery;
import com.cloudticket.pojo.entity.Post;
import com.cloudticket.pojo.vo.UserPostDetailVO;
import com.cloudticket.pojo.vo.UserPostVO;
import com.cloudticket.service.PostService;
import com.cloudticket.util.SensitiveWordFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class PostServiceImpl extends ServiceImpl<PostMapper, Post>implements PostService {

    private static final Integer TITLE_LIMIT =100;
    private static final Integer CONTEXT_LIMIT =2000;

    @Autowired
    SensitiveWordFilter sensitiveWordFilter;

    @Autowired
    PostMapper postMapper;

    @Override
    public Long createPost(PostCreateDTO postCreateDTO) {
        String title = postCreateDTO.getTitle();
        String content=postCreateDTO.getContent();
        if (title==null||title.trim().isEmpty()){
            throw new BaseException("标题不能为空");
        }
        title=title.trim();
        if (title.length()> TITLE_LIMIT){
            throw new BaseException("标题不能超过100字");
        }
        if (content==null||content.trim().isEmpty()){
            throw new BaseException("内容不能为空");
        }
        content=content.trim();
        if (content.length()> CONTEXT_LIMIT){
            throw new BaseException("内容不能超过2000字");
        }
        title=sensitiveWordFilter.filter(title);
        content=sensitiveWordFilter.filter(content);
        Long userId= BaseContext.getCurrentId();
        Post post=Post.builder()
                .userId(userId)
                .title(title)
                .content(content)
                .likeCount(0)
                .isDeleted(0)
                .build();
        try {
            save(post);
        } catch (Exception e) {
            log.error("帖子发布失败",e);
            throw new BaseException("帖子发布失败,请重试");
        }
        return post.getId();
    }

    @Override
    public CursorPageResult<UserPostVO> postsPage(UserPostPageQuery query) {
        int limit = query.getLimit() == null ? 10 : Math.clamp(query.getLimit(), 1, 50);
        Long userId=BaseContext.getCurrentId();
        List<UserPostVO> list=postMapper.selectPostPage(userId,null,query.getCursor(),limit+1);
        boolean hasMore = list.size() > limit;
        String nextCursor = null;
        if (hasMore){
            list = list.subList(0, limit);
            nextCursor = list.get(limit - 1).getPostId().toString();
        }
        return CursorPageResult.<UserPostVO>builder()
                .rows(list)
                .nextCursor(nextCursor)
                .hasMore(hasMore)
                .build();
    }

    @Override
    public UserPostDetailVO postDetail(Long postId) {
        Long userId=BaseContext.getCurrentId();
        UserPostDetailVO vo=postMapper.selectDetail(postId,userId);
        if (vo==null){
            throw new BaseException("帖子不存在");
        }
        return vo;
    }

    @Override
    public CursorPageResult<UserPostVO> postMinePage(UserPostPageQuery query) {
        int limit = query.getLimit() == null ? 10 : Math.clamp(query.getLimit(), 1, 50);
        Long userId=BaseContext.getCurrentId();
        List<UserPostVO> list=postMapper.selectPostPage(userId,userId,query.getCursor(),limit+1);
        boolean hasMore = list.size() > limit;
        String nextCursor = null;
        if (hasMore){
            list = list.subList(0, limit);
            nextCursor = list.get(limit - 1).getPostId().toString();
        }
        return CursorPageResult.<UserPostVO>builder()
                .rows(list)
                .nextCursor(nextCursor)
                .hasMore(hasMore)
                .build();
    }
}
