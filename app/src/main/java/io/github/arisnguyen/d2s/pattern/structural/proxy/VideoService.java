package io.github.arisnguyen.d2s.pattern.structural.proxy;

/**
 * Subject: the interface clients use to fetch videos from a (remote) catalogue.
 *
 * <p><b>Problem solved (Proxy):</b> the real service is remote, slow to connect to and guarded by
 * business rules. Stand-ins implementing the same interface add lazy connection, caching and access
 * control transparently - client code never changes.
 *
 * <p><b>Participants:</b> {@code VideoService} (Subject), {@link RemoteVideoService} (Real
 * Subject), {@link LazyVideoServiceProxy} (virtual proxy), {@link CachingVideoServiceProxy}
 * (caching proxy), {@link AccessControlVideoServiceProxy} (protection proxy). Proxies compose:
 * {@code AccessControl -> Caching -> Lazy -> Remote}; access control must be outermost so cached
 * premium content can never be served to an unauthorised caller.
 *
 * <p><b>When not to use:</b> when you can change the real subject directly, or when the added
 * behaviour is a cross-cutting concern applied to many unrelated interfaces (prefer a decorator
 * chain or AOP). Proxies keep the same contract; if the behaviour changes semantics (e.g. returns
 * stale data), document it.
 */
public interface VideoService {

    /**
     * @param videoId non-blank id
     * @return the video, never {@code null}
     * @throws VideoNotFoundException if no such video exists
     */
    Video getVideo(String videoId);
}
