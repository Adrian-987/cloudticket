package com.cloudticket.auth;

import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;

public class StpUserUtil {
    public static final StpLogic stpLogic=new StpLogic("User");

    private static final long TIMEOUT = 7 * 24 * 3600L;   // 绝对 7 天
    private static final long ACTIVE_TIMEOUT = -1L;       // 不启用活跃过期

    private StpUserUtil(){}

    public static void login(Long userId){
        stpLogic.login(userId,new SaLoginParameter()
                .setTimeout(TIMEOUT)
                .setActiveTimeout(ACTIVE_TIMEOUT));

    }
    public static String getTokenValue() {
        return stpLogic.getTokenValue();
    }
}
