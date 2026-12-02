package com.billy.rushhour.cli;

import com.billy.rushhour.model.Board;
import com.billy.rushhour.model.Coordinate;
import com.billy.rushhour.model.Vehicle;
import java.util.HashMap;
import java.util.Map;

/**
 * Renders an N x M Rush Hour board in the terminal with column letters
 * (a, b, c...) and row numbers (1, 2, 3...N), plus exit indicators for Hero A and Hero B.
 */
public class ConsoleRenderer {

    /**
     * Formats a {@link Board} as a readable ASCII table with column letters and row numbers.
     *
     * @param board board state to render
     * @return formatted multi-line string representation
     */
    public String render(Board board) {
        if (board == null) {
            throw new IllegalArgumentException("Board must not be null");
        }
        int rows = board.getRows();
        int cols = board.getCols();

        Map<Coordinate, String> cellLabels = new HashMap<>();
        for (Vehicle vehicle : board.getVehicles()) {
            String token = formatVehicleToken(vehicle.getId());
            for (Coordinate cell : vehicle.getOccupiedCells()) {
                cellLabels.put(cell, token);
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Exits -> Hero A: ").append(board.getExitA().toLabel())
                .append(" | Hero B: ").append(board.getExitB().toLabel()).append(System.lineSeparator());

        appendColumnHeader(sb, cols);
        for (int r = 0; r < rows; r++) {
            String rowNum = String.format("%2d", r + 1);
            sb.append(rowNum).append(" | ");
            for (int c = 0; c < cols; c++) {
                Coordinate coord = new Coordinate(r, c);
                String occupant = cellLabels.get(coord);
                if (occupant != null) {
                    sb.append(occupant);
                } else if (coord.equals(board.getExitA())) {
                    sb.append("XA");
                } else if (coord.equals(board.getExitB())) {
                    sb.append("XB");
                } else {
                    sb.append("..");
                }
                sb.append(" ");
            }
            sb.append("| ").append(rowNum).append(System.lineSeparator());
        }
        appendColumnHeader(sb, cols);
        return sb.toString();
    }

    /**
     * Appends a header/footer line containing column letter labels.
     *
     * @param sb   string builder target
     * @param cols number of columns M
     */
    private void appendColumnHeader(StringBuilder sb, int cols) {
        sb.append("     ");
        for (int c = 0; c < cols; c++) {
            String letters = Coordinate.columnToLetters(c);
            String padded = letters.length() == 1 ? letters + " " : letters.substring(0, 2);
            sb.append(padded).append(" ");
        }
        sb.append(System.lineSeparator());
    }

    /**
     * Normalizes a vehicle identifier into a 2-character display token.
     *
     * @param id raw vehicle id
     * @return 2-character token
     */
    private String formatVehicleToken(String id) {
        String trimmed = id.trim();
        if (trimmed.length() == 1) {
            return trimmed + trimmed;
        }
        return trimmed.substring(0, 2);
    }
}