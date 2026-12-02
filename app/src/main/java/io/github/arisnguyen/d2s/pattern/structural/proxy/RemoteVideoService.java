package io.github.arisnguyen.d2s.pattern.structural.proxy;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Real Subject: stands in for a remote catalogue. Construction models the expensive connection
 * handshake; every {@link #getVideo} models a network round trip.
 */
public final class RemoteVideoService implements VideoService {

    private final Map<String, Video> catalogue;

    public RemoteVideoService(List<Video> videos) {
        this.catalogue = Objects.requireNonNull(videos, "videos must not be null").stream()
                .collect(Collectors.toUnmodifiableMap(Video::id, Function.identity()));
    }

    @Override
    public Video getVideo(String videoId) {
        Objects.requireNonNull(videoId, "videoId must not be null");
        Video video = catalogue.get(videoId);
        if (video == null) {
            throw new VideoNotFoundException(videoId);
        }
        return video;
    }
}
