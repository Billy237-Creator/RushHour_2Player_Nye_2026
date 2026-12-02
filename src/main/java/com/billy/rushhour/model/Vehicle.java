package com.billy.rushhour.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Represents a sliding vehicle on the Rush Hour board with a fixed length,
 * an immutable orientation, and a top-left anchor coordinate.
 */
public class Vehicle {

    private final String id;
    private final VehicleKind kind;
    private final int length;
    private final Orientation orientation;
    private final Coordinate anchor;

    /**
     * Creates a new vehicle with a fixed orientation and length.
     *
     * @param id unique identifier of the vehicle (for example "A", "B", or "C1")
     * @param kind role of the vehicle (Hero A, Hero B, or neutral obstacle)
     * @param length vehicle length along its axis (must be positive, typically 2 or 3)
     * @param orientation fixed sliding orientation (horizontal or vertical)
     * @param anchor top-left coordinate occupied by the vehicle
     * @throws IllegalArgumentException if id is blank, kind or orientation or anchor is null,
     *                                  or length is less than or equal to zero
     */
    public Vehicle(String id, VehicleKind kind, int length, Orientation orientation, Coordinate anchor) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Vehicle id must not be null or blank");
        }
        if (kind == null) {
            throw new IllegalArgumentException("Vehicle kind must not be null");
        }
        if (length <= 0) {
            throw new IllegalArgumentException("Vehicle length must be positive: " + length);
        }
        if (orientation == null) {
            throw new IllegalArgumentException("Vehicle orientation must not be null");
        }
        if (anchor == null) {
            throw new IllegalArgumentException("Vehicle anchor coordinate must not be null");
        }
        this.id = id.trim();
        this.kind = kind;
        this.length = length;
        this.orientation = orientation;
        this.anchor = anchor;
    }

    /**
     * Returns the vehicle identifier.
     *
     * @return the vehicle id
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the role of this vehicle.
     *
     * @return the {@link VehicleKind}
     */
    public VehicleKind getKind() {
        return kind;
    }

    /**
     * Returns the length of this vehicle in grid cells.
     *
     * @return the vehicle length
     */
    public int getLength() {
        return length;
    }

    /**
     * Returns the fixed, immutable orientation of this vehicle.
     *
     * @return the {@link Orientation}
     */
    public Orientation getOrientation() {
        return orientation;
    }

    /**
     * Returns the top-left anchor coordinate of this vehicle.
     *
     * @return the anchor {@link Coordinate}
     */
    public Coordinate getAnchor() {
        return anchor;
    }

    /**
     * Computes and returns all grid coordinates currently occupied by this vehicle
     * from its anchor along its fixed orientation.
     *
     * @return an unmodifiable list of occupied {@link Coordinate} instances
     */
    public List<Coordinate> getOccupiedCells() {
        List<Coordinate> cells = new ArrayList<>(length);
        for (int offset = 0; offset < length; offset++) {
            if (orientation == Orientation.HORIZONTAL) {
                cells.add(new Coordinate(anchor.getRow(), anchor.getCol() + offset));
            } else {
                cells.add(new Coordinate(anchor.getRow() + offset, anchor.getCol()));
            }
        }
        return Collections.unmodifiableList(cells);
    }

    /**
     * Returns a copy of this vehicle slid along its fixed axis by the given number of cells.
     * Positive values slide right (for horizontal) or down (for vertical); negative values
     * slide left or up.
     *
     * @param steps number of grid cells to slide (may be positive, negative, or zero)
     * @return a new {@link Vehicle} instance at the translated anchor position
     */
    public Vehicle movedBy(int steps) {
        Coordinate newAnchor = (orientation == Orientation.HORIZONTAL)
                ? anchor.translate(0, steps)
                : anchor.translate(steps, 0);
        return new Vehicle(id, kind, length, orientation, newAnchor);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Vehicle other)) {
            return false;
        }
        return length == other.length
                && Objects.equals(id, other.id)
                && kind == other.kind
                && orientation == other.orientation
                && Objects.equals(anchor, other.anchor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, kind, length, orientation, anchor);
    }

    @Override
    public String toString() {
        return "Vehicle{" + id + ", kind=" + kind + ", len=" + length
                + ", " + orientation + ", anchor=" + anchor.toLabel() + "}";
    }
}