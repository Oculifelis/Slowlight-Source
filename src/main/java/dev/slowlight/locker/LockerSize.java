package dev.slowlight.locker;

/** How many columns and rows one locker holds. A wide locker shows two of these side by side. */
public record LockerSize(int columns, int rows) {
    public LockerSize {
        if (columns < 1 || columns > 15 || rows < 1 || rows > 4) {
            throw new IllegalArgumentException("locker size " + columns + "x" + rows + " is outside 1-15 columns, 1-4 rows");
        }
    }

    public int slots() {
        return columns * rows;
    }
}
