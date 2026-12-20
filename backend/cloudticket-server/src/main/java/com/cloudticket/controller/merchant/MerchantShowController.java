package com.cloudticket.controller.merchant;

import com.cloudticket.common.result.PageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.MerchantShowSaveDTO;
import com.cloudticket.pojo.dto.ShowPageQuery;
import com.cloudticket.pojo.vo.IdVO;
import com.cloudticket.pojo.vo.MerchantShowDetailVO;
import com.cloudticket.pojo.vo.MerchantShowVO;
import com.cloudticket.pojo.vo.ShowImportResultVO;
import com.cloudticket.service.ShowService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RequestMapping("/merchant")
@RestController
public class MerchantShowController {

    @Autowired
    ShowService showService;

    @PostMapping("/shows")
    public Result<IdVO> showCreate(@RequestBody @Valid MerchantShowSaveDTO showCreateDTO){
        IdVO idVO=showService.showcreate(showCreateDTO);
        return Result.success(idVO);
    }

    @PutMapping("/shows/{id}")
    public Result showUpdate(@RequestBody @Valid MerchantShowSaveDTO showCreateDTO, @PathVariable Long id){
            showService.showUpdate(id,showCreateDTO);
            return Result.success();
    }

    @GetMapping("/shows/page")
    public Result<PageResult<MerchantShowVO>> showPage(ShowPageQuery showPageQuery){
        PageResult<MerchantShowVO> pageResult=showService.showMerchantPage(showPageQuery);
        return Result.success(pageResult);
    }

    @GetMapping("/shows/{id}")
    public Result<MerchantShowDetailVO> showDetail(@PathVariable Long id){
        MerchantShowDetailVO showMerchantDetailVO=showService.showMerchantDetail(id);
        return Result.success(showMerchantDetailVO);
    }

    @PostMapping("/shows/{id}/submit")
    public Result showReview(@PathVariable Long id){
        showService.showReview(id);
        return Result.success();
    }

    @PostMapping("/shows/{id}/off-sale")
    public Result showOffSale(@PathVariable Long id){
        showService.showOffSale(id);
        return Result.success();
    }

    @PostMapping("/shows/import")
    public Result<ShowImportResultVO> importShows(@RequestParam("file") MultipartFile file) {
        return Result.success(showService.showImport(file));
    }

    @PostMapping("/shows/{id}/on-sale")
    public Result onSaleShow(@PathVariable Long id){
        showService.onSaleShow(id);
        return Result.success();
    }

    @DeleteMapping("/shows/{id}")
    public Result deleteShow(@PathVariable Long id){
        showService.deleteShow(id);
        return Result.success();
    }
}
