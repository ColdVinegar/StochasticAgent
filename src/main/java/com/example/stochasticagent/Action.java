package com.example.stochasticagent;

public enum Action {
    UP(-1, 0, "↑"), RIGHT(0, 1, "→"), DOWN(1, 0, "↓"), LEFT(0, -1, "←");
    private final int dRow, dCol;
    private final String symbol;
    Action(int dRow, int dCol, String symbol) { this.dRow = dRow; this.dCol = dCol; this.symbol = symbol; }
    public int getDRow() { return dRow; }
    public int getDCol() { return dCol; }
    public String getSymbol() { return symbol; }
    public Action left() { return values()[(ordinal() + 3) % 4]; }
    public Action right() { return values()[(ordinal() + 1) % 4]; }
}
