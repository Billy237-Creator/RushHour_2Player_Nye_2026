package com.billy.rushhour.engine;

import com.billy.rushhour.model.Board;
import com.billy.rushhour.model.Coordinate;
import com.billy.rushhour.model.Orientation;
import com.billy.rushhour.model.Vehicle;
import com.billy.rushhour.model.VehicleKind;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Core business rules engine for two-player Rush Hour on an N x M rectangular grid.
 * Supports multi-cell contiguous slides along each vehicle's fixed orientation axis,
 * exit moves for Hero Car A and Hero Car B, one-turn state-space generation,
 * and terminal win detection.
 */
public class GameEngine {

    /**
     * Computes all valid sliding moves (including multi-cell long slides) for a given vehicle
     * on the current board.
     *
     * @param board   current board state
     * @param vehicle vehicle to slide along its fixed axis
     * @return list of valid {@link Move} instances for this vehicle
     * @throws IllegalArgumentException if board or vehicle is null, or vehicle is not on the board
     */
    public List<Move> getValidMovesForVehicle(Board board, Vehicle vehicle) {
        if (board == null) {
            throw new IllegalArgumentException("Board must not be null");
        }
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle must not be null");
        }
        if (board.findVehicleById(vehicle.getId()).isEmpty()) {
            throw new IllegalArgumentException("Vehicle not found on board: " + vehicle.getId());
        }

        Set<Coordinate> occupiedByOthers = collectOccupiedByOthers(board, vehicle.getId());
        List<Move> moves = new ArrayList<>();

        int maxBackward = maxContiguousFreeSteps(board, vehicle, occupiedByOthers, -1);
        for (int step = -1; step >= -maxBackward; step--) {
            moves.add(new Move(vehicle.getId(), step));
        }

        int maxForward = maxContiguousFreeSteps(board, vehicle, occupiedByOthers, 1);
        for (int step = 1; step <= maxForward; step++) {
            moves.add(new Move(vehicle.getId(), step));
        }

        if (canSlideOutThroughExit(board, vehicle, occupiedByOthers)) {
            int exitStep = computeExitSlideSteps(board, vehicle);
            if (exitStep != 0) {
                moves.add(new Move(vehicle.getId(), exitStep));
            }
        }

        return Collections.unmodifiableList(moves);
    }

    /**
     * Computes all valid moves across every vehicle on the board.
     * Any vehicle (own Hero Car, opponent's Hero Car, or neutral obstacle) may be slid.
     *
     * @param board current board state
     * @return unmodifiable list of all valid {@link Move} instances
     */
    public List<Move> getAllValidMoves(Board board) {
        if (board == null) {
            throw new IllegalArgumentException("Board must not be null");
        }
        List<Move> allMoves = new ArrayList<>();
        for (Vehicle vehicle : board.getVehicles()) {
            allMoves.addAll(getValidMovesForVehicle(board, vehicle));
        }
        return Collections.unmodifiableList(allMoves);
    }

    /**
     * Generates all distinct valid board states reachable in one turn from the given board.
     *
     * @param board current board state
     * @return unmodifiable list of reachable {@link Board} states
     */
    public List<Board> getReachableBoardsInOneTurn(Board board) {
        if (board == null) {
            throw new IllegalArgumentException("Board must not be null");
        }
        List<Board> reachable = new ArrayList<>();
        Set<Board> seen = new HashSet<>();
        for (Move move : getAllValidMoves(board)) {
            Board next = applyMove(board, move);
            if (seen.add(next)) {
                reachable.add(next);
            }
        }
        return Collections.unmodifiableList(reachable);
    }

    /**
     * Applies a validated move to the board and returns the resulting board state.
     * If the move slides a hero vehicle out through its designated exit coordinate,
     * that hero vehicle is removed from the grid as having exited.
     *
     * @param board current board state
     * @param move  move to apply
     * @return resulting {@link Board} state
     * @throws IllegalArgumentException if the move is invalid on the given board
     */
    public Board applyMove(Board board, Move move) {
        if (board == null) {
            throw new IllegalArgumentException("Board must not be null");
        }
        if (move == null) {
            throw new IllegalArgumentException("Move must not be null");
        }
        Vehicle vehicle = board.findVehicleById(move.getVehicleId())
                .orElseThrow(() -> new IllegalArgumentException("Unknown vehicle: " + move.getVehicleId()));

        List<Move> validMoves = getValidMovesForVehicle(board, vehicle);
        if (!validMoves.contains(move)) {
            throw new IllegalArgumentException("Illegal move " + move + " for vehicle " + vehicle.getId());
        }

        Set<Coordinate> occupiedByOthers = collectOccupiedByOthers(board, vehicle.getId());
        if (canSlideOutThroughExit(board, vehicle, occupiedByOthers)
                && move.getSteps() == computeExitSlideSteps(board, vehicle)) {
            return board.withoutVehicle(vehicle.getId());
        }

        Vehicle shifted = vehicle.movedBy(move.getSteps());
        return board.withUpdatedVehicle(shifted);
    }

    /**
     * Determines whether a player has won on the given board (meaning their designated
     * Hero Car is no longer on the grid after exiting through its assigned exit point).
     *
     * @param board  current board state
     * @param player player to check
     * @return true if the player's Hero Car has exited the grid, false otherwise
     */
    public boolean hasWon(Board board, Player player) {
        if (board == null || player == null) {
            return false;
        }
        return board.findVehicleByKind(player.getHeroKind()).isEmpty();
    }

    /**
     * Returns the winning player if a terminal winning condition has been reached.
     *
     * @param board current board state
     * @return an {@link Optional} containing the winning {@link Player}, or empty if game is ongoing
     */
    public Optional<Player> getWinner(Board board) {
        if (hasWon(board, Player.HUMAN)) {
            return Optional.of(Player.HUMAN);
        }
        if (hasWon(board, Player.MACHINE)) {
            return Optional.of(Player.MACHINE);
        }
        return Optional.empty();
    }

    /**
     * Collects all grid cells occupied by vehicles other than the specified vehicle id.
     *
     * @param board             board state
     * @param excludedVehicleId id of the vehicle being moved
     * @return set of occupied coordinates
     */
    private Set<Coordinate> collectOccupiedByOthers(Board board, String excludedVehicleId) {
        Set<Coordinate> occupied = new HashSet<>();
        for (Vehicle other : board.getVehicles()) {
            if (!other.getId().equals(excludedVehicleId)) {
                occupied.addAll(other.getOccupiedCells());
            }
        }
        return occupied;
    }

    /**
     * Computes how many contiguous empty cells a vehicle can slide in a given direction
     * (-1 for left/up, +1 for right/down) without leaving grid bounds or colliding.
     *
     * @param board            board state
     * @param vehicle          vehicle being moved
     * @param occupiedByOthers cells occupied by other vehicles
     * @param direction        -1 or +1 along the vehicle's fixed axis
     * @return maximum number of valid contiguous steps in that direction
     */
    private int maxContiguousFreeSteps(Board board, Vehicle vehicle, Set<Coordinate> occupiedByOthers, int direction) {
        int steps = 0;
        while (true) {
            int candidateStep = (steps + 1) * direction;
            Vehicle candidate = vehicle.movedBy(candidateStep);
            boolean allClear = true;
            for (Coordinate cell : candidate.getOccupiedCells()) {
                if (!Board.isInside(cell, board.getRows(), board.getCols()) || occupiedByOthers.contains(cell)) {
                    allClear = false;
                    break;
                }
            }
            if (!allClear) {
                break;
            }
            steps++;
        }
        return steps;
    }

    /**
     * Checks whether a hero vehicle can exit the grid through its designated exit coordinate
     * along its fixed axis with an unobstructed path.
     *
     * @param board            board state
     * @param vehicle          candidate vehicle
     * @param occupiedByOthers cells occupied by other vehicles
     * @return true if the vehicle is a Hero Car and can legally exit through its target coordinate
     */
    private boolean canSlideOutThroughExit(Board board, Vehicle vehicle, Set<Coordinate> occupiedByOthers) {
        Coordinate targetExit;
        if (vehicle.getKind() == VehicleKind.HERO_A) {
            targetExit = board.getExitA();
        } else if (vehicle.getKind() == VehicleKind.HERO_B) {
            targetExit = board.getExitB();
        } else {
            return false;
        }

        if (vehicle.getOccupiedCells().contains(targetExit)) {
            return isPathClearToExit(board, vehicle, targetExit, occupiedByOthers);
        }

        int maxBackward = maxContiguousFreeSteps(board, vehicle, occupiedByOthers, -1);
        for (int step = -1; step >= -maxBackward; step--) {
            if (vehicle.movedBy(step).getOccupiedCells().contains(targetExit)) {
                return true;
            }
        }

        int maxForward = maxContiguousFreeSteps(board, vehicle, occupiedByOthers, 1);
        for (int step = 1; step <= maxForward; step++) {
            if (vehicle.movedBy(step).getOccupiedCells().contains(targetExit)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Verifies that all cells of a hero vehicle align with its exit axis and are not blocked.
     *
     * @param board            board state
     * @param vehicle          hero vehicle
     * @param targetExit       designated exit coordinate
     * @param occupiedByOthers cells occupied by other vehicles
     * @return true if aligned and unobstructed
     */
    private boolean isPathClearToExit(Board board, Vehicle vehicle, Coordinate targetExit, Set<Coordinate> occupiedByOthers) {
        if (vehicle.getOrientation() == Orientation.HORIZONTAL) {
            if (vehicle.getAnchor().getRow() != targetExit.getRow()) {
                return false;
            }
            int startCol = Math.min(vehicle.getAnchor().getCol(), targetExit.getCol());
            int endCol = Math.max(vehicle.getAnchor().getCol() + vehicle.getLength() - 1, targetExit.getCol());
            for (int c = startCol; c <= endCol; c++) {
                Coordinate cell = new Coordinate(targetExit.getRow(), c);
                if (!Board.isInside(cell, board.getRows(), board.getCols())) {
                    return false;
                }
                if (!vehicle.getOccupiedCells().contains(cell) && occupiedByOthers.contains(cell)) {
                    return false;
                }
            }
            return true;
        } else {
            if (vehicle.getAnchor().getCol() != targetExit.getCol()) {
                return false;
            }
            int startRow = Math.min(vehicle.getAnchor().getRow(), targetExit.getRow());
            int endRow = Math.max(vehicle.getAnchor().getRow() + vehicle.getLength() - 1, targetExit.getRow());
            for (int r = startRow; r <= endRow; r++) {
                Coordinate cell = new Coordinate(r, targetExit.getCol());
                if (!Board.isInside(cell, board.getRows(), board.getCols())) {
                    return false;
                }
                if (!vehicle.getOccupiedCells().contains(cell) && occupiedByOthers.contains(cell)) {
                    return false;
                }
            }
            return true;
        }
    }

    /**
     * Computes a synthetic non-zero step identifier representing an exit slide for a hero vehicle.
     *
     * @param board   board state
     * @param vehicle hero vehicle
     * @return positive or negative step count used to trigger exit removal
     */
    private int computeExitSlideSteps(Board board, Vehicle vehicle) {
        Coordinate exit = (vehicle.getKind() == VehicleKind.HERO_A) ? board.getExitA() : board.getExitB();
        if (vehicle.getOrientation() == Orientation.HORIZONTAL) {
            return exit.getCol() >= vehicle.getAnchor().getCol() ? board.getCols() : -board.getCols();
        } else {
            return exit.getRow() >= vehicle.getAnchor().getRow() ? board.getRows() : -board.getRows();
        }
    }
}