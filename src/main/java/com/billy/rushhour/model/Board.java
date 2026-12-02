package com.billy.rushhour.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Represents a rectangular N x M Rush Hour board containing vehicles with fixed
 * orientations and dedicated exit coordinates for Hero Car A and Hero Car B.
 */
public class Board {

    private final int rows;
    private final int cols;
    private final List<Vehicle> vehicles;
    private final Coordinate exitA;
    private final Coordinate exitB;

    /**
     * Creates a validated N x M board with explicit exit coordinates for Hero Car A and Hero Car B.
     *
     * @param rows     number of rows N (must be positive)
     * @param cols     number of columns M (must be positive)
     * @param vehicles list of vehicles currently placed on the board
     * @param exitA    target exit coordinate on the grid margin for Hero Car A
     * @param exitB    target exit coordinate on the grid margin for Hero Car B
     * @throws IllegalArgumentException if dimensions are invalid, vehicles are out of bounds,
     *                                  vehicles overlap, duplicate ids exist, or exit coordinates are invalid
     */
    public Board(int rows, int cols, List<Vehicle> vehicles, Coordinate exitA, Coordinate exitB) {
        if (rows <= 0) {
            throw new IllegalArgumentException("Number of rows N must be positive: " + rows);
        }
        if (cols <= 0) {
            throw new IllegalArgumentException("Number of columns M must be positive: " + cols);
        }
        if (vehicles == null) {
            throw new IllegalArgumentException("Vehicles list must not be null");
        }
        if (exitA == null || !isValidMarginCoordinate(exitA, rows, cols)) {
            throw new IllegalArgumentException("Invalid exit coordinate for Hero Car A: " + exitA);
        }
        if (exitB == null || !isValidMarginCoordinate(exitB, rows, cols)) {
            throw new IllegalArgumentException("Invalid exit coordinate for Hero Car B: " + exitB);
        }

        Set<String> seenIds = new HashSet<>();
        Set<Coordinate> occupied = new HashSet<>();
        List<Vehicle> validated = new ArrayList<>(vehicles.size());

        for (Vehicle vehicle : vehicles) {
            if (vehicle == null) {
                throw new IllegalArgumentException("Vehicle in board layout must not be null");
            }
            if (!seenIds.add(vehicle.getId())) {
                throw new IllegalArgumentException("Duplicate vehicle id: " + vehicle.getId());
            }
            for (Coordinate cell : vehicle.getOccupiedCells()) {
                if (!isInside(cell, rows, cols)) {
                    throw new IllegalArgumentException(
                            "Vehicle " + vehicle.getId() + " is out of grid bounds at " + cell.toLabel());
                }
                if (!occupied.add(cell)) {
                    throw new IllegalArgumentException(
                            "Vehicles overlap at coordinate " + cell.toLabel());
                }
            }
            validated.add(vehicle);
        }

        this.rows = rows;
        this.cols = cols;
        this.vehicles = Collections.unmodifiableList(validated);
        this.exitA = exitA;
        this.exitB = exitB;
    }

    /**
     * Checks whether a coordinate lies strictly inside the N x M grid.
     *
     * @param coordinate coordinate to check
     * @param rows       grid row count N
     * @param cols       grid column count M
     * @return true if inside bounds, false otherwise
     */
    public static boolean isInside(Coordinate coordinate, int rows, int cols) {
        return coordinate != null
                && coordinate.getRow() >= 0
                && coordinate.getRow() < rows
                && coordinate.getCol() >= 0
                && coordinate.getCol() < cols;
    }

    /**
     * Checks whether a coordinate lies on the outer margin of the N x M grid.
     *
     * @param coordinate coordinate to check
     * @param rows       grid row count N
     * @param cols       grid column count M
     * @return true if on the border of the grid, false otherwise
     */
    public static boolean isValidMarginCoordinate(Coordinate coordinate, int rows, int cols) {
        if (!isInside(coordinate, rows, cols)) {
            return false;
        }
        int r = coordinate.getRow();
        int c = coordinate.getCol();
        return r == 0 || r == rows - 1 || c == 0 || c == cols - 1;
    }

    /**
     * Returns the number of rows N.
     *
     * @return row count N
     */
    public int getRows() {
        return rows;
    }

    /**
     * Returns the number of columns M.
     *
     * @return column count M
     */
    public int getCols() {
        return cols;
    }

    /**
     * Returns an unmodifiable view of all vehicles on the board.
     *
     * @return list of vehicles
     */
    public List<Vehicle> getVehicles() {
        return vehicles;
    }

    /**
     * Returns the target exit coordinate for Hero Car A.
     *
     * @return exit coordinate for Hero Car A
     */
    public Coordinate getExitA() {
        return exitA;
    }

    /**
     * Returns the target exit coordinate for Hero Car B.
     *
     * @return exit coordinate for Hero Car B
     */
    public Coordinate getExitB() {
        return exitB;
    }

    /**
     * Finds a vehicle by its identifier if present on the board.
     *
     * @param vehicleId identifier to look up
     * @return an {@link Optional} containing the matching {@link Vehicle}, or empty if not found
     */
    public Optional<Vehicle> findVehicleById(String vehicleId) {
        if (vehicleId == null) {
            return Optional.empty();
        }
        String target = vehicleId.trim();
        for (Vehicle vehicle : vehicles) {
            if (vehicle.getId().equalsIgnoreCase(target)) {
                return Optional.of(vehicle);
            }
        }
        return Optional.empty();
    }

    /**
     * Finds the first vehicle of the given kind on the board.
     *
     * @param kind vehicle kind to search for
     * @return an {@link Optional} containing the matching {@link Vehicle}, or empty if not found
     */
    public Optional<Vehicle> findVehicleByKind(VehicleKind kind) {
        if (kind == null) {
            return Optional.empty();
        }
        for (Vehicle vehicle : vehicles) {
            if (vehicle.getKind() == kind) {
                return Optional.of(vehicle);
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the vehicle occupying the given coordinate, or empty if the cell is unoccupied.
     *
     * @param coordinate cell coordinate to inspect
     * @return an {@link Optional} containing the occupying {@link Vehicle}, or empty if free
     */
    public Optional<Vehicle> getVehicleAt(Coordinate coordinate) {
        if (coordinate == null) {
            return Optional.empty();
        }
        for (Vehicle vehicle : vehicles) {
            if (vehicle.getOccupiedCells().contains(coordinate)) {
                return Optional.of(vehicle);
            }
        }
        return Optional.empty();
    }

    /**
     * Creates a new board with one vehicle replaced by an updated version (for example after sliding).
     *
     * @param updatedVehicle replacement vehicle with the same id
     * @return a new validated {@link Board}
     * @throws IllegalArgumentException if no vehicle with the same id exists or the move is invalid
     */
    public Board withUpdatedVehicle(Vehicle updatedVehicle) {
        if (updatedVehicle == null) {
            throw new IllegalArgumentException("Updated vehicle must not be null");
        }
        List<Vehicle> nextVehicles = new ArrayList<>(vehicles.size());
        boolean replaced = false;
        for (Vehicle current : vehicles) {
            if (current.getId().equals(updatedVehicle.getId())) {
                nextVehicles.add(updatedVehicle);
                replaced = true;
            } else {
                nextVehicles.add(current);
            }
        }
        if (!replaced) {
            throw new IllegalArgumentException("Vehicle not found on board: " + updatedVehicle.getId());
        }
        return new Board(rows, cols, nextVehicles, exitA, exitB);
    }

    /**
     * Creates a new board with an added or replaced vehicle (useful for the board editor).
     *
     * @param vehicle vehicle to place on the board
     * @return a new validated {@link Board}
     */
    public Board withUpsertedVehicle(Vehicle vehicle) {
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle must not be null");
        }
        List<Vehicle> nextVehicles = new ArrayList<>();
        boolean replaced = false;
        for (Vehicle current : vehicles) {
            if (current.getId().equalsIgnoreCase(vehicle.getId())) {
                if (!replaced) {
                    nextVehicles.add(vehicle);
                    replaced = true;
                }
            } else {
                nextVehicles.add(current);
            }
        }
        if (!replaced) {
            nextVehicles.add(vehicle);
        }
        return new Board(rows, cols, nextVehicles, exitA, exitB);
    }

    /**
     * Creates a new board without the vehicle matching the given id (useful for the board editor).
     *
     * @param vehicleId id of the vehicle to remove
     * @return a new validated {@link Board}
     */
    public Board withoutVehicle(String vehicleId) {
        if (vehicleId == null || vehicleId.isBlank()) {
            throw new IllegalArgumentException("Vehicle id must not be null or blank");
        }
        String target = vehicleId.trim();
        List<Vehicle> nextVehicles = new ArrayList<>();
        for (Vehicle current : vehicles) {
            if (!current.getId().equalsIgnoreCase(target)) {
                nextVehicles.add(current);
            }
        }
        return new Board(rows, cols, nextVehicles, exitA, exitB);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Board other)) {
            return false;
        }
        return rows == other.rows
                && cols == other.cols
                && Objects.equals(vehicles, other.vehicles)
                && Objects.equals(exitA, other.exitA)
                && Objects.equals(exitB, other.exitB);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rows, cols, vehicles, exitA, exitB);
    }
}