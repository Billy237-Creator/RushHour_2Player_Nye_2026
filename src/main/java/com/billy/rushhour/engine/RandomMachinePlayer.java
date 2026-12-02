package com.billy.rushhour.engine;

import com.billy.rushhour.model.Board;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/**
 * Machine opponent for two-player Rush Hour that generates all board states reachable
 * in one valid turn and selects one uniformly at random.
 */
public class RandomMachinePlayer {

    private final GameEngine engine;
    private final Random random;

    /**
     * Creates a random machine player using a default {@link Random} instance.
     *
     * @param engine game engine used to compute reachable one-turn board states
     */
    public RandomMachinePlayer(GameEngine engine) {
        this(engine, new Random());
    }

    /**
     * Creates a random machine player with a custom {@link Random} generator
     * (helpful for deterministic unit tests).
     *
     * @param engine game engine used to compute reachable one-turn board states
     * @param random random generator used for uniform selection
     */
    public RandomMachinePlayer(GameEngine engine, Random random) {
        this.engine = Objects.requireNonNull(engine, "GameEngine must not be null");
        this.random = Objects.requireNonNull(random, "Random must not be null");
    }

    /**
     * Generates all valid board states reachable in one turn from {@code board} and
     * picks one uniformly at random.
     *
     * @param board current board state
     * @return an {@link Optional} containing the chosen next {@link Board},
     *         or empty if no valid move exists
     */
    public Optional<Board> chooseNextBoard(Board board) {
        List<Board> candidates = engine.getReachableBoardsInOneTurn(board);
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        int index = random.nextInt(candidates.size());
        return Optional.of(candidates.get(index));
    }
}
