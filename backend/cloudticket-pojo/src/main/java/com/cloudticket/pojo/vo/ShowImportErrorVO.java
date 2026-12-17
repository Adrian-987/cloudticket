package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ShowImportErrorVO {
    /** Excel 行号（表头是第 1 行，数据从 2 开始） */
    private Integer row;
    private String reason;
}


