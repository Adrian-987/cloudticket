package com.cloudticket.pojo.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

@Getter
@AllArgsConstructor
public enum StockFlowStatus {
    /** DEDUCTED（已扣）/ ORDERED（已落库）/ RELEASED（已释放） */
    DEDUCTED(0,"已扣"),
    ORDERED(1,"已落库"),
    RELEASED(2,"已释放");

    private final Integer code;
    private final String desc;

    public static StockFlowStatus of(Integer code){
        if (code==null){
            return null;
        }
        for (StockFlowStatus status:values()){
            if (Objects.equals(status.code, code)){
                return status;
            }
        }
        return null;
    }
}
