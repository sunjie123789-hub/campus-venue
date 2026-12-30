package edu.campus.venue.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.campus.venue.cache.*;
import edu.campus.venue.vo.VenueVO;
import edu.campus.venue.common.PageResult;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.junit.jupiter.api.Assertions.*;

class CacheTest {
    private static class MemoryStore extends RedisStore {
        private final Map<String,String> data = new HashMap<>();
        private int version;
        MemoryStore() { super(Optional.empty(),"test"); }
        @Override public String generation(){ return String.valueOf(version); }
        @Override public String get(String key){ return data.get(key); }
        @Override public void put(String key,String value){ data.put(key,value); }
        @Override public void invalidate(){ version++; }
    }

    @Test void rollingWindowExpiresRequestsIndividually() {
        var limiter = new RequestLimiter(new RedisStore(Optional.empty(),"test"));
        assertEquals(0,limiter.local("u",2,100));
        assertEquals(0,limiter.local("u",2,120));
        assertEquals(59900,limiter.local("u",2,200));
        assertEquals(0,limiter.local("v",2,200));
        assertEquals(0,limiter.local("u",2,60100));
        assertEquals(19,limiter.local("u",2,60101));
    }

    @Test void invalidateAfterCommitOnly() {
        var store = new MemoryStore();
        var cache = new VenueCache(store,new ObjectMapper());
        var first = new VenueVO("1","自习室","STUDY",10,true,0);
        var updated = new VenueVO("1","新自习室","STUDY",20,true,1);
        cache.detail(1,()->first);
        var page=cache.firstPage(20,()->new PageResult<>(List.of(first),1,1,20));
        assertEquals(page,cache.firstPage(20,()->fail("应命中缓存")));
        TransactionSynchronizationManager.initSynchronization();
        try {
            cache.invalidateAfterCommit();
            assertEquals(first,cache.detail(1,()->updated));
            TransactionSynchronizationManager.getSynchronizations().forEach(sync->sync.afterCommit());
            assertEquals(updated,cache.detail(1,()->updated));
            assertEquals(updated,cache.firstPage(20,()->new PageResult<>(List.of(updated),1,1,20)).items().get(0));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test void unavailableStoreBypassesCache() {
        var cache=new VenueCache(new RedisStore(Optional.empty(),"test"),new ObjectMapper());
        var v=new VenueVO("1","图书馆","LIBRARY",10,true,0);
        assertSame(v,cache.detail(1,()->v));
        assertThrows(IllegalStateException.class,()->cache.detail(1,()->{throw new IllegalStateException();}));
    }
}
