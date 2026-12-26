package com.cloudticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudticket.pojo.entity.Post;
import com.cloudticket.pojo.vo.UserPostDetailVO;
import com.cloudticket.pojo.vo.UserPostHotVO;
import com.cloudticket.pojo.vo.UserPostVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PostMapper extends BaseMapper<Post> {
    List<UserPostVO> selectPostPage(@Param("viewerId") Long viewerId,
                                    @Param("authorId") Long authorId,
                                    @Param("cursor") Long cursor,
                                    @Param("limit") Integer limit);

    UserPostDetailVO selectDetail(@Param("postId") Long postId,
                                  @Param("viewerId")Long viewerId);

    List<UserPostHotVO> selectPostsByIds(@Param("ids") List<Long> ids);
}
