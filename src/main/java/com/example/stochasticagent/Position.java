package com.example.stochasticagent;

import java.util.Objects;

public final class Position {
    private final int row;
    private final int col;

    public Position(int row, int col) { this.row = row; this.col = col; }
    public int getRow() { return row; }
    public int getCol() { return col; }
    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Position p)) return false;
        return row == p.row && col == p.col;
    }
    @Override public int hashCode() { return Objects.hash(row, col); }
    @Override public String toString() { return "(" + (row + 1) + ", " + (col + 1) + ")"; }
}
