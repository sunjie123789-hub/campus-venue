package edu.campus.venue.config;

import java.time.Duration;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import redis.clients.jedis.*;

@Configuration
public class RedisConfig {
    @Bean(destroyMethod="close")
    @ConditionalOnProperty(name="campus.redis.enabled", havingValue="true")
    JedisPooled redisClient(@Value("${campus.redis.host}") String host,
                            @Value("${campus.redis.port}") int port,
                            @Value("${campus.redis.password}") String password) {
        var config=DefaultJedisClientConfig.builder().connectionTimeoutMillis(350).socketTimeoutMillis(350);
        if(!password.isEmpty()) config.password(password);
        var pool=new GenericObjectPoolConfig<Connection>();
        pool.setMaxTotal(12);
        pool.setMaxWait(Duration.ofMillis(150));
        return new JedisPooled(pool,new HostAndPort(host,port),config.build());
    }
}
