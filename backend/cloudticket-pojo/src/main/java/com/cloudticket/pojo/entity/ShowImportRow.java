package com.cloudticket.pojo.entity;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class ShowImportRow {

    @ExcelProperty("演出名称")
    private String title;

    /** 中文分类名：演唱会/话剧/音乐会/脱口秀/音乐节/其他 */
    @ExcelProperty("分类")
    private String category;

    @ExcelProperty("场馆名称")
    private String venueName;

    @ExcelProperty("简介")
    private String detail;

    @ExcelProperty("观演须知")
    private String guide;
}
