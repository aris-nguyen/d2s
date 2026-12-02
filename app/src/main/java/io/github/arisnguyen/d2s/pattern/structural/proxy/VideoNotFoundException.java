package io.github.arisnguyen.d2s.pattern.structural.proxy;

/** The requested video does not exist. */
public class VideoNotFoundException extends RuntimeException {

    public VideoNotFoundException(String videoId) {
        super("Video not found: " + videoId);
    }
}
