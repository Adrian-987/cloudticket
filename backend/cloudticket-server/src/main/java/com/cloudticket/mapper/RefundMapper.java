package com.cloudticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudticket.pojo.entity.Refund;
import com.cloudticket.pojo.vo.MerchantRefundVO;
import com.cloudticket.pojo.vo.UserRefundVO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface RefundMapper extends BaseMapper<Refund> {
    List<UserRefundVO> userPage(Long userId, Integer status, Integer limit, Long cursor);

    List<MerchantRefundVO> merchantPage(Long merchantId, Integer status, Integer limit, Long cursor, Long showId,Integer isVip);
}
