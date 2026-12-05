package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 订单下的票（契约 04 §4.3 tickets[]） */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserTicketVO {

    private String ticketNo;

    private Integer status;

    /** 有效 / 已核销 / 已退款 / 已作废 */
    private String statusDesc;

    /** 票来源池：1公开 2会员 */
    private Integer pool;

    /** 公开池 / 会员池 */
    private String poolDesc;
}
