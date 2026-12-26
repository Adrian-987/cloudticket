package com.cloudticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudticket.pojo.dto.UserCommentPageQuery;
import com.cloudticket.pojo.entity.Comment;
import com.cloudticket.pojo.vo.UserCommentReplyVO;
import com.cloudticket.pojo.vo.UserCommentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
    List<UserCommentVO> commentPage(@Param("showId")Long showId,
                                    @Param("cursor")Long cursor,
                                    @Param("limit")Integer limit);

    List<UserCommentReplyVO> selectReplies(@Param("rootId") Long rootId,
                                           @Param("cursor") Long cursor,
                                           @Param("limit") int limit);
}
