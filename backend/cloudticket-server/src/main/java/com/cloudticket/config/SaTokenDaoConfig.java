package com.cloudticket.config;

import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.dao.SaTokenDaoForRedisTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.concurrent.TimeUnit;

/**
 * Sa-Token 持久层覆盖配置。
 *
 * <p>项目 Redis 连接工厂是 Redisson，而 sa-token-redis-template 1.46 的 update 默认用
 * {@code SET key value XX KEEPTTL}（Expiration.keepTtl()），Redisson 适配层不支持，会发出
 * {@code SET ... PX -2000 XX} 导致 {@code ERR invalid expire time}。
 * 这里按框架源码注释中的兼容写法覆盖 update：查剩余 TTL 后写回，保持 TTL 不变，
 * key 不存在时不创建（对齐 XX 语义）。</p>
 */
@Configuration
public class SaTokenDaoConfig {

    //代替satoken原有的saTokenDao对象,而重写update方法,其他方法走父类
    @Bean
    @Primary
    public SaTokenDao saTokenDaoForRedisson() {
        return new SaTokenDaoForRedisTemplate() {
            @Override
            public void update(String key, String value) {
                String finalKey = wrapKey(key);
                Long expireMs = stringRedisTemplate.getExpire(finalKey, TimeUnit.MILLISECONDS);
                if (expireMs == null || expireMs == SaTokenDao.NOT_VALUE_EXPIRE) {
                    return;
                }
                if (expireMs == SaTokenDao.NEVER_EXPIRE) {
                    stringRedisTemplate.opsForValue().set(finalKey, value);
                } else {
                    stringRedisTemplate.opsForValue().set(finalKey, value, expireMs, TimeUnit.MILLISECONDS);
                }
            }
        };
    }
}
