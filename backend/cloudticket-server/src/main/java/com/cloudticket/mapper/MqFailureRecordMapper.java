package com.cloudticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudticket.pojo.entity.MqFailureRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqFailureRecordMapper extends BaseMapper<MqFailureRecord> {
}
