package com.billy.rushhour.engine;

import com.billy.rushhour.model.VehicleKind;

/**
 * Represents a participant in the two-player Rush Hour game along with
 * their assigned target vehicle ("Hero Car").
 */
public enum Player {
    /**
     * Human player who moves first and controls Hero Car A.
     */
    HUMAN(VehicleKind.HERO_A),

    /**
     * Machine opponent who controls Hero Car B and picks uniformly at random
     * among all board states reachable in one valid turn.
     */
    MACHINE(VehicleKind.HERO_B);

    private final VehicleKind heroKind;

    /**
     * Creates a player enum constant bound to its target hero vehicle kind.
     *
     * @param heroKind target vehicle kind for this player
     */
    Player(VehicleKind heroKind) {
        this.heroKind = heroKind;
    }

    /**
     * Returns the {@link VehicleKind} controlled as the target vehicle by this player.
     *
     * @return the hero vehicle kind
     */
    public VehicleKind getHeroKind() {
        return heroKind;
    }

    /**
     * Returns the opposing player.
     *
     * @return {@link #MACHINE} if this is {@link #HUMAN}, or {@link #HUMAN} if this is {@link #MACHINE}
     */
    public Player opponent() {
        return this == HUMAN ? MACHINE : HUMAN;
    }
}
