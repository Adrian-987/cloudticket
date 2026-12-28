package com.cloudticket.auth;

import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;

public class StpAdminUtil {
    public static final StpLogic stpLogic=new StpLogic("Admin");

    private static final long TIMEOUT = 24 * 3600L;   // 绝对 1 天
    private static final long ACTIVE_TIMEOUT = 30 * 60L;       // 活跃过期 30 分钟

    private StpAdminUtil(){}

    public static void login(Long userId){
        stpLogic.login(userId,new SaLoginParameter()
                .setTimeout(TIMEOUT)
                .setActiveTimeout(ACTIVE_TIMEOUT));

    }
    public static String getTokenValue() {
        return stpLogic.getTokenValue();
    }
}
