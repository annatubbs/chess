package chess;

import java.io.Serializable;
import java.util.Objects;

/**
 * Represents a single square position on a chess board
 * <p>
 * Note: You can add to this class, but you may not alter
 * signature of the existing methods.
 */

//***NOTE: row and col are numbers 1-8, inclusive. They are NOT indexes. Get index in array by subtracting 1.

public class ChessPosition implements Serializable {
    private final int row;
    private final int col;

    public boolean inRange() {
        return row >= 1 && row <= 8 && col >= 1 && col <= 8;
    }

    // constructor
    public ChessPosition(int row, int col) {
        this.row = row;
        this.col = col;
    }

    /**
     * @return which row this position is in
     * 1 codes for the bottom row
     */
    public int getRow() {
        return row;
    }

    /**
     * @return which column this position is in
     * 1 codes for the left column
     */
    public int getColumn() {
        return col;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ChessPosition that = (ChessPosition) o;
        return row == that.row && col == that.col;
    }

    @Override
    public int hashCode() {
        return Objects.hash(row, col);
    }

    @Override
    public String toString() {
        return "(" + Integer.toString(row) + ", " + Integer.toString(col) + ")";
    }
}
