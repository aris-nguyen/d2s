package io.github.arisnguyen.d2s.pattern.structural.proxy;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

/** Demo: lazy connection, caching and access control layered in front of a remote service. */
public class ProxyMain {
    public static void main(String[] args) {
        var lazy = new LazyVideoServiceProxy(() -> {
            System.out.println("Connecting to remote catalogue...");
            return new RemoteVideoService(List.of(
                    new Video("v1", "Intro to Proxy", false),
                    new Video("v2", "Masterclass", true)));
        });
        var cache = new CachingVideoServiceProxy(lazy, Duration.ofMinutes(5), Clock.systemUTC());
        VideoService free = new AccessControlVideoServiceProxy(cache,
                new AccessControlVideoServiceProxy.Viewer("alice", false));

        System.out.println("Connected yet? " + lazy.isInitialized());
        System.out.println(free.getVideo("v1"));
        System.out.println(free.getVideo("v1"));
        System.out.println("Cache hits=" + cache.hits() + " misses=" + cache.misses());
        try {
            free.getVideo("v2");
        } catch (AccessDeniedException e) {
            System.out.println("Denied: " + e.getMessage());
        }
    }
}
