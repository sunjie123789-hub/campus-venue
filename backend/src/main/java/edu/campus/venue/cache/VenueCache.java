package edu.campus.venue.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.*;
import edu.campus.venue.common.PageResult;
import edu.campus.venue.vo.VenueVO;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.*;

@Component
public class VenueCache {
    private final RedisStore store;
    private final ObjectMapper json;
    public VenueCache(RedisStore store,ObjectMapper json) {
        this.store=store;
        this.json=json;
    }

    public VenueVO detail(long id,Supplier<VenueVO> load) {
        return read("detail:"+id,json.constructType(VenueVO.class),load);
    }

    public PageResult<VenueVO> firstPage(int size,Supplier<PageResult<VenueVO>> load) {
        return read("page:"+size,json.getTypeFactory().constructParametricType(PageResult.class,VenueVO.class),load);
    }

    private <T> T read(String suffix,JavaType type,Supplier<T> load) {
        String version=store.generation();
        if(version==null) return load.get();
        String key=version+":"+suffix;
        String cached=store.get(key);
        if(cached!=null) {
            try {
                T value=json.readValue(cached,type);
                if(value!=null) return value;
            } catch(JsonProcessingException ignored) { /* 缓存损坏时重新查询 */ }
        }
        T value=load.get();
        try {
            store.put(key,json.writeValueAsString(value));
        } catch(JsonProcessingException ignored) { /* 缓存写入失败不影响查询 */ }
        return value;
    }

    // 提交后切换版本，旧查询即使晚于更新写回，也只会写入旧版本。
    public void invalidateAfterCommit() {
        if(!TransactionSynchronizationManager.isSynchronizationActive()) {
            store.invalidate();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { store.invalidate(); }
        });
    }
}
