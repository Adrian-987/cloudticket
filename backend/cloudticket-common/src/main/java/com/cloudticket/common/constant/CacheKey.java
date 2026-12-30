package com.cloudticket.common.constant;

/**
 * Redis 缓存 key 统一前缀与模板（P2）
 * 约定：cloudticket:{业务域}:{对象}:{维度...}
 */
public final class CacheKey {

    private CacheKey() {
    }

    public static final String PREFIX = "cloudticket:";

    /** 用户端演出列表：前缀 + city:category:pageNum:pageSize:keyword */
    public static final String SHOW_LIST = PREFIX + "show:list:";

    /** 演出详情（P2 多级缓存用）：前缀 + showId */
    public static final String SHOW_DETAIL = PREFIX + "show:detail:";

    /** 场次票档余量：前缀 + sessionId */
    public static final String SESSION_STOCK = PREFIX + "stock:";

    /** 热门演出 ZSet：前缀 + 日期（yyyyMMdd） */
    public static final String SHOW_HOT = PREFIX + "hot:shows:";

    public static final String STOCK_REAL=PREFIX+"stock:real:";


    public static final String STOCK_MEMBER=PREFIX+"stock:member:";

    public static final String IDCARD=PREFIX+"idcard:";

    public static final String LIMIT=PREFIX+"limit:";

    /** P3 扣减流水（对账依据）：前缀 + orderNo */
    public static final String ORDER_STOCK=PREFIX+"order:stock:";

    public  static final String POST_LIKE = PREFIX + "post:like:";

    public static final  String HOT_POST = PREFIX + "hot:posts";

    public static final String SIGN = PREFIX + "sign:";

    public static final String UV_SHOW=PREFIX+"uv:show:";

    public static final String UV_DAU=PREFIX+"uv:dau:";

    public static final String GEO_VENUE = PREFIX + "geo:venues";

    // 订单创建与库存对账互斥锁
    public static final String ORDER_LOCK = PREFIX + "lock:order:";
}
