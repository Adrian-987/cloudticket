package com.cloudticket.controller.user;

import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.RefundCreateDTO;
import com.cloudticket.pojo.dto.UserRefundPageQuery;
import com.cloudticket.pojo.vo.RefundApplyVO;
import com.cloudticket.pojo.vo.UserRefundVO;
import com.cloudticket.service.RefundService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
public class UserRefundController {

    @Autowired
    RefundService refundService;

    @PostMapping("/refunds")
    public Result<RefundApplyVO> applyRefund(@RequestBody @Valid RefundCreateDTO refundCreateDTO){
        RefundApplyVO refundApplyVO=refundService.apply(refundCreateDTO);
        return Result.success(refundApplyVO);
    }

    @GetMapping("/refunds/page")
    public Result<CursorPageResult<UserRefundVO>> refundPage(UserRefundPageQuery userRefundPageQuery){
        CursorPageResult<UserRefundVO> cursorPageResult=refundService.userRefundPage(userRefundPageQuery);
        return Result.success(cursorPageResult);
    }
}
