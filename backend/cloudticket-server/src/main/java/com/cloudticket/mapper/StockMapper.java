package com.cloudticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudticket.pojo.entity.SessionCategoryStock;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

public interface StockMapper extends BaseMapper<SessionCategoryStock> {
    int saveCount(@Param("sessionId") Long sessionId,
                  @Param("categoryId") Long categoryId,
                  @Param("size1") int size1,
                  @Param("size2") int size2);

    int cancelCount(@Param("sessionId") Long sessionId,
                    @Param("categoryId") Long categoryId,
                    @Param("cnt") Integer cnt);

    /** 扣会员池（sold_member_count + n，条件 member_stock - sold_member_count >= n） */
    int saveMemberCount(@Param("sessionId") Long sessionId,
                        @Param("categoryId") Long categoryId,
                        @Param("size") int size);

    /** 回补会员池（sold_member_count - n） */
    int cancelMemberCount(@Param("sessionId") Long sessionId,
                          @Param("categoryId") Long categoryId,
                          @Param("cnt") Integer cnt);

    List<SessionCategoryStock> selectSellableStock(@Param("sids") Set<Long> sids);
}
