package edu.campus.venue.cache;

import java.util.*;
import java.util.function.Function;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.exceptions.JedisException;

@Component
public class RedisStore {
    private final Optional<JedisPooled> client;
    private final String prefix;
    private volatile long retryAfter;

    public RedisStore(Optional<JedisPooled> client, @Value("${campus.redis.namespace}") String namespace) {
        this.client=client;
        this.prefix=namespace+":";
    }

    // 连接异常后短暂跳过远端访问，避免每个请求都等待超时。
    private <T> T execute(Function<JedisPooled,T> operation) {
        if(client.isEmpty() || System.currentTimeMillis()<retryAfter) return null;
        try {
            return operation.apply(client.get());
        } catch(JedisException e) {
            retryAfter=System.currentTimeMillis()+5000;
            LoggerFactory.getLogger(RedisStore.class).warn("Redis 暂不可用，5 秒后重试，原因 {}",e.getClass().getSimpleName());
            return null;
        }
    }

    public String generation() {
        return execute(c -> {
            String key=prefix+"venues:version";
            String version=c.get(key);
            if(version!=null) return version;
            c.setnx(key,UUID.randomUUID().toString());
            return c.get(key);
        });
    }

    public void invalidate() {
        execute(c -> c.set(prefix+"venues:version",UUID.randomUUID().toString()));
    }

    public String get(String key) {
        return execute(c -> c.get(prefix+"venues:"+key));
    }

    public void put(String key,String value) {
        execute(c -> c.setex(prefix+"venues:"+key,60,value));
    }

    // 在一次 Lua 调用中清除过期请求、检查额度和记录本次请求。返回还需等待的毫秒数。
    private static final String WINDOW = """
        local t = redis.call('TIME')
        local now = t[1] * 1000 + math.floor(t[2] / 1000)
        local window = tonumber(ARGV[1])
        redis.call('ZREMRANGEBYSCORE', KEYS[1], '-inf', now-window)
        if redis.call('ZCARD', KEYS[1]) >= tonumber(ARGV[2]) then
          local first = redis.call('ZRANGE', KEYS[1], 0, 0, 'WITHSCORES')
          return math.max(1, tonumber(first[2]) + window - now)
        end
        redis.call('ZADD', KEYS[1], now, ARGV[3])
        redis.call('PEXPIRE', KEYS[1], window)
        return 0
        """;

    public Long retryMillis(String key,int limit,long window) {
        return execute(c -> (Long)c.eval(WINDOW,List.of(prefix+"rate:"+key),
                List.of(Long.toString(window),Integer.toString(limit),UUID.randomUUID().toString())));
    }
}
