package org.acme;

import com.fasterxml.jackson.annotation.JsonAnySetter;

/**
 * The data source's {@code element.json}: an object keyed by symbol, e.g. {@code {"H": {...}, "He": {...}}}.
 * <p>
 * Jackson calls {@link #put} for every symbol, so no {@code Map} is needed.
 */
public class ElementTable {
    private String[] symbols = new String[128];
    private Element[] elements = new Element[128];
    private int size;

    @JsonAnySetter
    public void put(String symbol, Element element) {
        if (size == symbols.length) {
            symbols = java.util.Arrays.copyOf(symbols, size * 2);
            elements = java.util.Arrays.copyOf(elements, size * 2);
        }
        symbols[size] = symbol;
        elements[size] = element;
        size++;
    }

    public Element get(String symbol) {
        for (int i = 0; i < size; i++) {
            if (symbols[i].equals(symbol)) {
                return elements[i];
            }
        }
        return null;
    }
}
