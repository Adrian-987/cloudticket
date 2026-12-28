package com.cloudticket.auth;

import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;

public class StpMerchantUtil {
    public static final StpLogic stpLogic=new StpLogic("Merchant");

    private static final long TIMEOUT = 15 * 24 * 3600L;   // 绝对 15 天
    private static final long ACTIVE_TIMEOUT = 3 * 24 * 3600L;   // 活跃过期 3 天

    private StpMerchantUtil(){}

    public static void login(Long userId){
        stpLogic.login(userId,new SaLoginParameter()
                .setTimeout(TIMEOUT)
                .setActiveTimeout(ACTIVE_TIMEOUT));

    }
    public static String getTokenValue() {
        return stpLogic.getTokenValue();
    }
}
