package io.github.arisnguyen.d2s.pattern.structural.proxy;

import java.util.Objects;

/**
 * Protection proxy: only lets premium subscribers reach premium videos. It is bound to one
 * {@link Viewer} (typically one per request/session).
 *
 * <p>Premium status is only known after the lookup, so the proxy fetches first and checks second;
 * deny happens before the video is returned, and stack this proxy <i>outside</i> any cache.
 */
public final class AccessControlVideoServiceProxy implements VideoService {

    /**
     * Identity of the caller.
     *
     * @param name    user name
     * @param premium whether the user has a premium subscription
     */
    public record Viewer(String name, boolean premium) {
        public Viewer {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("name must not be null or blank");
            }
        }
    }

    private final VideoService delegate;
    private final Viewer viewer;

    public AccessControlVideoServiceProxy(VideoService delegate, Viewer viewer) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        this.viewer = Objects.requireNonNull(viewer, "viewer must not be null");
    }

    @Override
    public Video getVideo(String videoId) {
        Video video = delegate.getVideo(videoId);
        if (video.premium() && !viewer.premium()) {
            throw new AccessDeniedException(viewer.name() + " needs a premium subscription for " + videoId);
        }
        return video;
    }
}
