package com.billy.rushhour.model;

import java.util.Objects;

/**
 * Represents a zero-based grid coordinate (row, col) independent of display notation,
 * while supporting human-readable label conversion (letters a, b, c... for columns and
 * numbers 1, 2, 3... for rows).
 */
public class Coordinate {

    private final int row;
    private final int col;

    /**
     * Creates a new grid coordinate.
     *
     * @param row zero-based row index (0 corresponds to row 1)
     * @param col zero-based column index (0 corresponds to column 'a')
     */
    public Coordinate(int row, int col) {
        this.row = row;
        this.col = col;
    }

    /**
     * Returns the zero-based row index.
     *
     * @return the row index
     */
    public int getRow() {
        return row;
    }

    /**
     * Returns the zero-based column index.
     *
     * @return the column index
     */
    public int getCol() {
        return col;
    }

    /**
     * Returns a new coordinate shifted by the given row and column deltas.
     *
     * @param deltaRow change in row index
     * @param deltaCol change in column index
     * @return the shifted coordinate
     */
    public Coordinate translate(int deltaRow, int deltaCol) {
        return new Coordinate(this.row + deltaRow, this.col + deltaCol);
    }

    /**
     * Formats this coordinate using 1-based row numbers and lowercase column letters
     * (for example, row 0 and col 0 becomes "a1").
     *
     * @return the formatted label
     */
    public String toLabel() {
        return columnToLetters(col) + (row + 1);
    }

    /**
     * Converts a zero-based column index into lowercase letters (0 -> "a", 25 -> "z", 26 -> "aa").
     *
     * @param colIndex zero-based column index
     * @return column label in lowercase letters
     * @throws IllegalArgumentException if colIndex is negative
     */
    public static String columnToLetters(int colIndex) {
        if (colIndex < 0) {
            throw new IllegalArgumentException("Column index must be non-negative: " + colIndex);
        }
        StringBuilder sb = new StringBuilder();
        int current = colIndex;
        do {
            int remainder = current % 26;
            sb.append((char) ('a' + remainder));
            current = (current / 26) - 1;
        } while (current >= 0);
        return sb.reverse().toString();
    }

    /**
     * Parses a human-readable coordinate label such as "a1" or "l6" into a {@link Coordinate}.
     *
     * @param label coordinate label containing column letters followed by a 1-based row number
     * @return the parsed zero-based coordinate
     * @throws IllegalArgumentException if the label format is invalid
     */
    public static Coordinate fromLabel(String label) {
        if (label == null) {
            throw new IllegalArgumentException("Coordinate label must not be null");
        }
        String trimmed = label.trim().toLowerCase();
        int i = 0;
        while (i < trimmed.length() && Character.isLetter(trimmed.charAt(i))) {
            i++;
        }
        if (i == 0 || i == trimmed.length()) {
            throw new IllegalArgumentException("Invalid coordinate label: " + label);
        }
        String letters = trimmed.substring(0, i);
        String rowPart = trimmed.substring(i);

        int colIndex = 0;
        for (int idx = 0; idx < letters.length(); idx++) {
            char ch = letters.charAt(idx);
            if (ch < 'a' || ch > 'z') {
                throw new IllegalArgumentException("Invalid column character in label: " + label);
            }
            colIndex = colIndex * 26 + (ch - 'a' + 1);
        }
        colIndex -= 1;

        int rowNumber;
        try {
            rowNumber = Integer.parseInt(rowPart);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid row number in label: " + label, ex);
        }
        if (rowNumber < 1) {
            throw new IllegalArgumentException("Row number must be >= 1: " + label);
        }
        return new Coordinate(rowNumber - 1, colIndex);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Coordinate other)) {
            return false;
        }
        return row == other.row && col == other.col;
    }

    @Override
    public int hashCode() {
        return Objects.hash(row, col);
    }

    @Override
    public String toString() {
        return toLabel() + " (" + row + "," + col + ")";
    }
}