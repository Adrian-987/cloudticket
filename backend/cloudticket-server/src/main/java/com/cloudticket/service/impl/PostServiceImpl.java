package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.mapper.PostLikeMapper;
import com.cloudticket.mapper.PostMapper;
import com.cloudticket.pojo.dto.PostCreateDTO;
import com.cloudticket.pojo.dto.UserPostPageQuery;
import com.cloudticket.pojo.entity.Post;
import com.cloudticket.pojo.entity.PostLike;
import com.cloudticket.pojo.vo.UserPostDetailVO;
import com.cloudticket.pojo.vo.UserPostHotVO;
import com.cloudticket.pojo.vo.UserPostVO;
import com.cloudticket.service.PostService;
import com.cloudticket.util.SensitiveWordFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class PostServiceImpl extends ServiceImpl<PostMapper, Post>implements PostService {

    private static final Integer TITLE_LIMIT =100;
    private static final Integer CONTEXT_LIMIT =2000;

    private static final RedisScript<Long> LIKE_SCRIPT;
    private static final RedisScript<Long> UNLIKE_SCRIPT;
    static {
        DefaultRedisScript<Long> s1 = new DefaultRedisScript<>();
        s1.setLocation(new ClassPathResource("lua/post_like.lua"));
        s1.setResultType(Long.class);
        LIKE_SCRIPT = s1;

        DefaultRedisScript<Long> s2 = new DefaultRedisScript<>();
        s2.setLocation(new ClassPathResource("lua/post_unlike.lua"));
        s2.setResultType(Long.class);
        UNLIKE_SCRIPT = s2;
    }


    @Autowired
    SensitiveWordFilter sensitiveWordFilter;

    @Autowired
    PostMapper postMapper;

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    @Autowired
    PostLikeMapper postLikeMapper;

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

    @Override
    public void postDelete(Long id) {
        Long userId=BaseContext.getCurrentId();
        Post post = getById(id);
        if (post==null||post.getIsDeleted()==1){
            throw new BaseException("该帖子不存在");
        }
        if (!userId.equals(post.getUserId())){
            throw new BaseException("无权操作该帖子");
        }
        Boolean success=lambdaUpdate().eq(Post::getId,id)
                .eq(Post::getIsDeleted,0)
                .eq(Post::getUserId,userId)
                .set(Post::getIsDeleted,1)
                .update();
        if (!success){
            throw new BaseException("帖子不存在");
        }
        try {
            stringRedisTemplate.opsForZSet().remove(CacheKey.HOT_POST,String.valueOf(id));
        }catch (Exception e){
            log.warn("删除帖子移出热榜失败 postId={}", id, e);
        }
    }

    @Override
    public List<UserPostHotVO> postHot(Integer limit) {
        int n = limit == null ? 10 : Math.clamp(limit, 1, 50);
        Set<String> set=stringRedisTemplate.opsForZSet().reverseRange(CacheKey.HOT_POST,0,n-1);
        if (set == null || set.isEmpty()) {
            return List.of();
        }
        List<Long> ids=set.stream().map(Long::valueOf).toList();
        List<UserPostHotVO> list=postMapper.selectPostsByIds(ids);
        Map<Long,UserPostHotVO> map=list.stream().collect(Collectors.toMap(UserPostHotVO::getPostId,v->v));
        List<UserPostHotVO> result=new ArrayList<>();
        int rank=1;
        for (Long id:ids){
            UserPostHotVO vo=map.get(id);
            if (vo==null){
                try {
                    stringRedisTemplate.opsForZSet().remove(CacheKey.HOT_POST,String.valueOf(id));
                } catch (Exception e) {
                    log.warn("清理热榜失效帖子失败 postId={}", id, e);
                }
                continue;
            }
            vo.setRank(rank++);
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void postLike(Long postId) {
        Long userId = BaseContext.getCurrentId();
        String uid = String.valueOf(userId);
        String pid = String.valueOf(postId);
        String likeKey = CacheKey.POST_LIKE + postId;
        if (Boolean.TRUE.equals(stringRedisTemplate.opsForSet().isMember(likeKey,uid))){
           return;
        }
        Post post=getById(postId);
        if (post==null||post.getIsDeleted()==1){
            throw new BaseException("帖子不存在");
        }
        PostLike postLike=PostLike.builder().postId(postId)
                .userId(userId)
                .build();
        try {
            postLikeMapper.insert(postLike);
        } catch (DuplicateKeyException e) {
            try {
                stringRedisTemplate.opsForSet().add(likeKey,uid);
            } catch (Exception ex) {
                log.warn("点赞自愈 Set 失败 postId={} userId={}", postId, userId, e);
            }
            return;
        }
        boolean updated = lambdaUpdate()
                .eq(Post::getId, postId)
                .eq(Post::getIsDeleted, 0)
                .setSql("like_count = like_count + 1")
                .update();
        if (!updated) {
            throw new BaseException("帖子不存在");   // 并发被删 → 回滚 insert
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    stringRedisTemplate.execute(LIKE_SCRIPT,
                            List.of(likeKey, CacheKey.HOT_POST), uid, pid);
                } catch (Exception e) {
                    log.warn("点赞同步 Redis 失败 postId={} userId={}", postId, userId, e);
                }
            }
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unLike(Long postId) {
        Long userId = BaseContext.getCurrentId();
        String uid = String.valueOf(userId);
        String pid = String.valueOf(postId);
        String likeKey = CacheKey.POST_LIKE + postId;
        int delete=postLikeMapper.delete(Wrappers.lambdaQuery(PostLike.class)
                .eq(PostLike::getPostId,postId)
                .eq(PostLike::getUserId,userId));
        if (delete==0){
            try {
                stringRedisTemplate.opsForSet().remove(likeKey,uid);
            }catch (Exception e){
                log.warn("取消点赞清理 Set 失败 postId={} userId={}", postId, userId, e);
            }
            return;
        }
        lambdaUpdate().eq(Post::getId,postId)
                .setSql("like_count = GREATEST(like_count - 1, 0)")
                .update();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    stringRedisTemplate.execute(UNLIKE_SCRIPT,
                            List.of(likeKey, CacheKey.HOT_POST), uid, pid);
                } catch (Exception e) {
                    log.warn("取消点赞同步 Redis 失败 postId={} userId={}", postId, userId, e);
                }
            }
        });
    }
}
