package com.billy.rushhour.engine;

import java.util.Objects;

/**
 * Represents a single sliding move of a vehicle along its fixed orientation axis
 * by a signed number of contiguous grid cells.
 */
public class Move {

    private final String vehicleId;
    private final int steps;

    /**
     * Creates a sliding move for the specified vehicle.
     *
     * @param vehicleId identifier of the vehicle to slide
     * @param steps     number of cells to slide (positive for right/down, negative for left/up; must be non-zero)
     * @throws IllegalArgumentException if vehicleId is null/blank or steps is zero
     */
    public Move(String vehicleId, int steps) {
        if (vehicleId == null || vehicleId.isBlank()) {
            throw new IllegalArgumentException("Vehicle id must not be null or blank");
        }
        if (steps == 0) {
            throw new IllegalArgumentException("Move steps must be non-zero");
        }
        this.vehicleId = vehicleId.trim();
        this.steps = steps;
    }

    /**
     * Returns the identifier of the vehicle being moved.
     *
     * @return the vehicle id
     */
    public String getVehicleId() {
        return vehicleId;
    }

    /**
     * Returns the signed number of cells slid along the vehicle's fixed axis.
     *
     * @return signed step count
     */
    public int getSteps() {
        return steps;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Move other)) {
            return false;
        }
        return steps == other.steps && Objects.equals(vehicleId, other.vehicleId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(vehicleId, steps);
    }

    @Override
    public String toString() {
        String sign = steps > 0 ? "+" : "";
        return vehicleId + " (" + sign + steps + ")";
    }
}