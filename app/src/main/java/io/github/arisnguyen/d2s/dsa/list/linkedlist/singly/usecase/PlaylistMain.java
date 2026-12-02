package io.github.arisnguyen.d2s.dsa.list.linkedlist.singly.usecase;

/** Demo: queue songs, jump the queue, skip ahead and loop the playlist. */
public final class PlaylistMain {

    private PlaylistMain() {
    }

    public static void main(String[] args) {
        Track first = new Track("Blue in Green", "Miles Davis", 337);
        Track second = new Track("Take Five", "Dave Brubeck", 324);
        Track third = new Track("So What", "Miles Davis", 562);
        Track urgent = new Track("Giant Steps", "John Coltrane", 287);

        Playlist playlist = new Playlist("Evening jazz");
        playlist.enqueue(first);
        playlist.enqueue(second);
        playlist.enqueue(third);
        playlist.setRepeatAll(true);

        System.out.println("Playing: " + playlist.advance().orElseThrow());
        playlist.playNext(urgent);
        System.out.println("Queued after play-next: " + describe(playlist));
        System.out.println("Remaining: " + playlist.remainingSeconds() + "s");

        System.out.println("Playing: " + playlist.advance().orElseThrow());
        System.out.println("Skip to: " + playlist.skipTo(third));
        System.out.println("Repeat-all rotated queue: " + describe(playlist));
    }

    private static String describe(Playlist playlist) {
        StringBuilder sb = new StringBuilder();
        for (Track track : playlist.upNext()) {
            if (sb.length() > 0) {
                sb.append(" | ");
            }
            sb.append(track);
        }
        return sb.toString();
    }
}
