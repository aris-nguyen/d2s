package io.github.arisnguyen.d2s.dsa.tree.usecase;

import java.util.Objects;
import java.util.OptionalInt;

import io.github.arisnguyen.d2s.dsa.hashtable.HashTableADT;
import io.github.arisnguyen.d2s.dsa.hashtable.separatechaining.SeparateChainingHashTable;
import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;
import io.github.arisnguyen.d2s.dsa.tree.BinarySearchTree;
import io.github.arisnguyen.d2s.dsa.tree.TreeADT;
import io.github.arisnguyen.d2s.dsa.tree.TreeTraversalOrder;

/**
 * Use case: game leaderboard keeping each player's best score and serving the top N.
 * <p>
 * Problem: scores arrive constantly and the "top 10" screen is read far more often than it changes. Keeping
 * entries in a search tree ordered by score means the top N is simply the first N elements of a reverse in-order
 * traversal: O(h + N), with no re-sorting. A hash table keyed by player finds (and replaces) a player's previous
 * entry in O(1).
 * <p>
 * Complexity: {@code submit} O(h); {@code top(n)} O(h + n); {@code rankOf} O(rank).
 */
public final class Leaderboard {
    private final TreeADT<ScoreEntry> ranking = new BinarySearchTree<>();
    private final HashTableADT<String, ScoreEntry> bestByPlayer = new SeparateChainingHashTable<>();

    /**
     * Records a score; only a strictly better score than the player's current best changes the board.
     *
     * @return true when the leaderboard changed
     */
    public boolean submit(String player, int score) {
        ScoreEntry candidate = new ScoreEntry(player, score);
        ScoreEntry current = this.bestByPlayer.get(player);
        if (current != null) {
            if (current.score() >= score)
                return false;
            this.ranking.remove(current);
        }
        this.ranking.add(candidate);
        this.bestByPlayer.insert(player, candidate);
        return true;
    }

    /** @return the n best entries, best first (fewer when the board is smaller) */
    public ArrayList<ScoreEntry> top(int n) {
        return this.ranking.largest(n);
    }

    /** @return the 1-based rank of the player (1 = best), empty when the player has no score */
    public OptionalInt rankOf(String player) {
        Objects.requireNonNull(player, "player must not be null");
        ScoreEntry entry = this.bestByPlayer.get(player);
        if (entry == null)
            return OptionalInt.empty();

        int rank = 1;
        var best = this.ranking.traverse(TreeTraversalOrder.REVERSE_IN_ORDER);
        while (best.hasNext() && !best.next().equals(entry))
            rank++;
        return OptionalInt.of(rank);
    }

    public int playerCount() {
        return this.bestByPlayer.size();
    }
}
