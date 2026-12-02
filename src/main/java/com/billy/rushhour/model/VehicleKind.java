package com.billy.rushhour.model;

/**
 * Identifies the role of a vehicle in the two-player Rush Hour game.
 */
public enum VehicleKind {
    /**
     * Target vehicle ("Hero Car A") controlled by the human player.
     */
    HERO_A,

    /**
     * Target vehicle ("Hero Car B") controlled by the machine player.
     */
    HERO_B,

    /**
     * Neutral obstacle vehicle that can slide along its fixed axis to block or clear paths.
     */
    OBSTACLE
}