package com.quicktype.android;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Provides curated word lists grouped by difficulty.
 */
public final class WordBank {

    private static final List<String> EASY_WORDS = Arrays.asList(
        "cat", "dog", "sun", "run", "sky", "box", "cup", "hat", "map", "pen",
        "red", "blue", "fast", "jump", "code", "play", "word", "type", "game", "star",
        "wind", "fire", "rain", "tree", "book", "desk", "lamp", "moon", "gold", "ship",
        "bird", "fish", "frog", "snow", "cake", "milk", "time", "song", "bell", "door",
        "key", "lock", "road", "hill", "lake", "wave", "sand", "rock", "leaf", "seed"
    );

    private static final List<String> MEDIUM_WORDS = Arrays.asList(
        "planet", "rocket", "silver", "bridge", "forest", "castle", "dragon", "window",
        "garden", "pocket", "stream", "mirror", "shadow", "orange", "purple", "winter",
        "summer", "spring", "autumn", "market", "flight", "signal", "button", "screen",
        "laptop", "server", "client", "method", "object", "string", "number", "vector",
        "matrix", "puzzle", "target", "hunter", "knight", "wizard", "shield", "hammer",
        "anchor", "beacon", "canyon", "desert", "island", "valley", "spirit", "energy"
    );

    private static final List<String> HARD_WORDS = Arrays.asList(
        "algorithm", "keyboard", "adventure", "lightning", "framework", "interface",
        "exception", "compiler", "architect", "discovery", "frequency", "blueprint",
        "chronicle", "labyrinth", "precision", "challenge", "momentum", "spectrum",
        "velocity", "threshold", "astronomy", "telescope", "hurricane", "avalanche",
        "butterfly", "pineapple", "chocolate", "microphone", "satellite", "submarine",
        "encryption", "repository", "middleware", "concurrency", "polymorphism",
        "abstraction", "performance", "optimization", "synchronization", "configuration"
    );

    private WordBank() {
    }

    public static String nextWord(int level, Random rng) {
        int roll = rng.nextInt(100);
        if (level <= 2) {
            return roll < 75 ? pick(EASY_WORDS, rng) : pick(MEDIUM_WORDS, rng);
        } else if (level <= 5) {
            if (roll < 30) {
                return pick(EASY_WORDS, rng);
            } else if (roll < 85) {
                return pick(MEDIUM_WORDS, rng);
            }
            return pick(HARD_WORDS, rng);
        } else {
            if (roll < 15) {
                return pick(EASY_WORDS, rng);
            } else if (roll < 55) {
                return pick(MEDIUM_WORDS, rng);
            }
            return pick(HARD_WORDS, rng);
        }
    }

    private static String pick(List<String> pool, Random rng) {
        return pool.get(rng.nextInt(pool.size()));
    }
}
