package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.pojo.dto.MerchantRefundPageQuery;
import com.cloudticket.pojo.dto.RefundCreateDTO;
import com.cloudticket.pojo.dto.UserRefundPageQuery;
import com.cloudticket.pojo.entity.Orders;
import com.cloudticket.pojo.entity.Refund;
import com.cloudticket.pojo.vo.MerchantRefundVO;
import com.cloudticket.pojo.vo.RefundApplyVO;
import com.cloudticket.pojo.vo.RefundAuditVO;

public interface RefundService extends IService<Refund>{
    RefundApplyVO apply(RefundCreateDTO dto);

    RefundAuditVO audit(Long id, Boolean agree, String remark);

    void markRetry(Refund refund);

    CursorPageResult userRefundPage(UserRefundPageQuery userRefundPageQuery);

    public void doRefund(Orders order, Refund refund);

    CursorPageResult<MerchantRefundVO> merchantRefundPage(MerchantRefundPageQuery merchantRefundPageQuery);
}
