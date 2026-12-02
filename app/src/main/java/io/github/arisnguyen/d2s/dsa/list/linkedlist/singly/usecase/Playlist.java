package io.github.arisnguyen.d2s.dsa.list.linkedlist.singly.usecase;

import java.util.Objects;
import java.util.Optional;

import io.github.arisnguyen.d2s.dsa.list.linkedlist.singly.SinglyLinkedList;

/**
 * Music play queue built on {@link SinglyLinkedList}.
 *
 * <p>
 * <b>Why a singly linked list:</b> a player only ever moves forward. It takes
 * the next song from the front, users append songs at the back ("add to
 * queue") or push one to the front ("play next"), and with repeat-all the
 * finished song goes to the back. All of those are O(1) on a list with a tail
 * pointer, with no shifting and no resizing, and each song costs only one
 * forward pointer.
 *
 * <p>
 * <b>Complexity</b> (n = queued tracks): {@code enqueue}, {@code playNext},
 * {@code advance}, {@code upNextCount}: O(1); {@code remove}, {@code skipTo},
 * {@code remainingSeconds}: O(n).
 */
public final class Playlist {

    private final String name;
    private final SinglyLinkedList<Track> upNext = new SinglyLinkedList<>();
    private Track nowPlaying;
    private boolean repeatAll;

    public Playlist(String name) {
        this.name = Objects.requireNonNull(name, "name must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
    }

    public String name() {
        return name;
    }

    /** Appends a track to the end of the queue. O(1). */
    public void enqueue(Track track) {
        upNext.addLast(Objects.requireNonNull(track, "track must not be null"));
    }

    /** Makes a track the very next one to be played. O(1). */
    public void playNext(Track track) {
        upNext.addFirst(Objects.requireNonNull(track, "track must not be null"));
    }

    /**
     * Finishes the current track and starts the next one. With repeat-all on,
     * the finished track goes to the back of the queue.
     *
     * @return the track now playing, or empty when the queue ran out
     */
    public Optional<Track> advance() {
        if (nowPlaying != null && repeatAll) {
            upNext.addLast(nowPlaying);
        }
        nowPlaying = upNext.isEmpty() ? null : upNext.removeFirst();
        return Optional.ofNullable(nowPlaying);
    }

    /**
     * Jumps to the first queued occurrence of {@code track}, dropping the tracks
     * before it.
     *
     * @throws IllegalArgumentException if the track is not queued (queue unchanged)
     */
    public Track skipTo(Track track) {
        Objects.requireNonNull(track, "track must not be null");
        if (!upNext.contains(track)) {
            throw new IllegalArgumentException("Track is not in the queue: " + track);
        }
        while (!upNext.get(0).equals(track)) {
            upNext.removeFirst();
        }
        advance();
        return nowPlaying;
    }

    /** Removes the first queued occurrence of {@code track}. */
    public boolean remove(Track track) {
        return upNext.remove(track);
    }

    public void setRepeatAll(boolean repeatAll) {
        this.repeatAll = repeatAll;
    }

    public boolean isRepeatAll() {
        return repeatAll;
    }

    public Optional<Track> nowPlaying() {
        return Optional.ofNullable(nowPlaying);
    }

    /** Tracks waiting to play, in play order. */
    public Iterable<Track> upNext() {
        return upNext;
    }

    public int upNextCount() {
        return upNext.size();
    }

    /** Playing time left in the queue, excluding the current track. */
    public long remainingSeconds() {
        long total = 0;
        for (Track track : upNext) {
            total += track.durationSeconds();
        }
        return total;
    }

    /** Stops playback and empties the queue. */
    public void stop() {
        nowPlaying = null;
        upNext.clear();
    }
}
