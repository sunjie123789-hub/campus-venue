package edu.campus.venue.service;

import edu.campus.venue.cache.RedisStore;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class RequestLimiter {
    public enum Group {
        LOGIN(60), BOOKING(12), ASSISTANT(30), EXPORT(6);
        private final int limit;
        Group(int limit) { this.limit=limit; }
    }

    private static final long MINUTE=60_000;
    private final RedisStore store;
    private final Map<String,ArrayDeque<Long>> windows=new HashMap<>();
    private long nextCleanup;

    public RequestLimiter(RedisStore store) {
        this.store=store;
    }

    public long retrySeconds(Group group,String identity) {
        String key=group.name()+":"+identity;
        Long wait=store.retryMillis(key,group.limit,MINUTE);
        if(wait==null) wait=local(key,group.limit,System.currentTimeMillis());
        return (wait+999)/1000;
    }

    synchronized long local(String key,int limit,long now) {
        if(now>=nextCleanup) {
            windows.values().removeIf(queue -> queue.getLast()<=now-MINUTE);
            nextCleanup=now+MINUTE;
        }
        if(windows.size()>=20_000 && !windows.containsKey(key)) return MINUTE;
        var times=windows.computeIfAbsent(key,k -> new ArrayDeque<>());
        while(!times.isEmpty() && times.getFirst()<=now-MINUTE) times.removeFirst();
        if(times.size()>=limit) return times.getFirst()+MINUTE-now;
        times.addLast(now);
        return 0;
    }
}
