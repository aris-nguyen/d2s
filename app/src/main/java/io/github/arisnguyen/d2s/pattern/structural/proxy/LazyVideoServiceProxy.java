package io.github.arisnguyen.d2s.pattern.structural.proxy;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Virtual proxy: defers creating (connecting) the real service until the first call, and does so
 * at most once even under concurrent first calls.
 */
public final class LazyVideoServiceProxy implements VideoService {

    private final Supplier<? extends VideoService> factory;
    private volatile VideoService target;

    public LazyVideoServiceProxy(Supplier<? extends VideoService> factory) {
        this.factory = Objects.requireNonNull(factory, "factory must not be null");
    }

    @Override
    public Video getVideo(String videoId) {
        return target().getVideo(videoId);
    }

    /** Whether the real service has been created yet. */
    public boolean isInitialized() {
        return target != null;
    }

    private VideoService target() {
        VideoService local = target;
        if (local == null) {
            synchronized (this) {
                local = target;
                if (local == null) {
                    local = Objects.requireNonNull(factory.get(), "factory returned null");
                    target = local;
                }
            }
        }
        return local;
    }
}
