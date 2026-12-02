package io.github.arisnguyen.d2s.dsa.tree.usecase;

import java.util.Objects;

/**
 * A player's score on the leaderboard. Natural order is ascending score; on equal scores the alphabetically
 * smaller player name ranks higher (sorts later), so the highest rank is always the tree maximum.
 *
 * @param player player name, non-blank
 * @param score  score achieved
 */
public record ScoreEntry(String player, int score) implements Comparable<ScoreEntry> {
    public ScoreEntry {
        Objects.requireNonNull(player, "player must not be null");
        if (player.isBlank())
            throw new IllegalArgumentException("player must not be blank");
    }

    @Override
    public int compareTo(ScoreEntry other) {
        int byScore = Integer.compare(this.score, other.score);
        return byScore != 0 ? byScore : other.player.compareTo(this.player);
    }
}
