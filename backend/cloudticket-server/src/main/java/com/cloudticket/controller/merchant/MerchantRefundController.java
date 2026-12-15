package com.cloudticket.controller.merchant;

import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.MerchantAuditDTO;
import com.cloudticket.pojo.dto.MerchantRefundPageQuery;
import com.cloudticket.pojo.vo.MerchantRefundVO;
import com.cloudticket.pojo.vo.RefundAuditVO;
import com.cloudticket.service.RefundService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/merchant")
public class MerchantRefundController {

    @Autowired
    RefundService refundService;


    @GetMapping("/refunds/page")
    public Result<CursorPageResult<MerchantRefundVO>> merchantRefundPage(MerchantRefundPageQuery merchantRefundPageQuery){
        CursorPageResult<MerchantRefundVO> cursorPageResult=refundService.merchantRefundPage(merchantRefundPageQuery);
        return Result.success(cursorPageResult);
    }

    @PostMapping("/refunds/{id}/audit")
    public Result<RefundAuditVO> refundAudit(@PathVariable Long id, @RequestBody @Valid MerchantAuditDTO DTO){
        RefundAuditVO refundAuditVO=refundService.audit(id,DTO.getApproved(),DTO.getRemark());
        return Result.success(refundAuditVO);
    }
}
