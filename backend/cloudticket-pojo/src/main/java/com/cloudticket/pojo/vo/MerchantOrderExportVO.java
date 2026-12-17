package com.cloudticket.pojo.vo;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class MerchantOrderExportVO {

    @ExcelProperty("订单号")
    private String orderNo;

    @ExcelProperty("演出名称")
    private String showTitle;

    @ExcelProperty("实付金额")
    private BigDecimal payAmount;

    @ExcelProperty("订单状态")
    private String statusDesc;

    @ExcelProperty("支付时间")
    private LocalDateTime payTime;

    @ExcelProperty("下单时间")
    private LocalDateTime createTime;

    /** 数字状态：SQL 映射进来，service 用它翻译成 statusDesc；@ExcelIgnore 不输出到 Excel */
    @ExcelIgnore
    private Integer status;
}
