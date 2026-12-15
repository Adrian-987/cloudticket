package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.pojo.dto.RefundCreateDTO;
import com.cloudticket.pojo.entity.Refund;
import com.cloudticket.pojo.vo.RefundApplyVO;

public interface RefundService extends IService<Refund>{
    public RefundApplyVO apply(RefundCreateDTO dto);
}
