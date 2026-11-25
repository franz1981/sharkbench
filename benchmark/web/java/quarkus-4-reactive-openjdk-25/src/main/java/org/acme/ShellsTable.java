package org.acme;

import com.fasterxml.jackson.annotation.JsonAnySetter;

/**
 * The data source's {@code shells.json}: an object keyed by symbol, e.g. {@code {"H": [1], "Li": [2, 1]}}.
 * <p>
 * Jackson calls {@link #put} for every symbol and binds each array to a primitive {@code int[]}.
 */
public class ShellsTable {
    private String[] symbols = new String[128];
    private int[][] shells = new int[128][];
    private int size;

    @JsonAnySetter
    public void put(String symbol, int[] shellsOfSymbol) {
        if (size == symbols.length) {
            symbols = java.util.Arrays.copyOf(symbols, size * 2);
            shells = java.util.Arrays.copyOf(shells, size * 2);
        }
        symbols[size] = symbol;
        shells[size] = shellsOfSymbol;
        size++;
    }

    public int[] get(String symbol) {
        for (int i = 0; i < size; i++) {
            if (symbols[i].equals(symbol)) {
                return shells[i];
            }
        }
        return null;
    }
}
