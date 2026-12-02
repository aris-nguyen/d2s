package io.github.arisnguyen.d2s.pattern.structural.proxy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Caching proxy: remembers successful lookups for a time-to-live. Failures
 * ({@link VideoNotFoundException}) are never cached. Time comes from an injected {@link Clock} so
 * expiry is testable.
 *
 * <p>Trade-off: callers may see data up to {@code ttl} old.
 */
public final class CachingVideoServiceProxy implements VideoService {

    private record Entry(Video video, Instant expiresAt) { }

    private final VideoService delegate;
    private final Duration ttl;
    private final Clock clock;
    private final Map<String, Entry> cache = new ConcurrentHashMap<>();
    private final LongAdder hits = new LongAdder();
    private final LongAdder misses = new LongAdder();

    public CachingVideoServiceProxy(VideoService delegate, Duration ttl, Clock clock) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        this.ttl = Objects.requireNonNull(ttl, "ttl must not be null");
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("ttl must be positive but was " + ttl);
        }
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public Video getVideo(String videoId) {
        Objects.requireNonNull(videoId, "videoId must not be null");
        Entry entry = cache.get(videoId);
        if (entry != null && clock.instant().isBefore(entry.expiresAt())) {
            hits.increment();
            return entry.video();
        }
        misses.increment();
        Video video = delegate.getVideo(videoId);
        cache.put(videoId, new Entry(video, clock.instant().plus(ttl)));
        return video;
    }

    public long hits() {
        return hits.sum();
    }

    public long misses() {
        return misses.sum();
    }
}
