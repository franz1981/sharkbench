package org.acme;

/**
 * One entry of the data source's {@code element.json}.
 * <p>
 * A mutable class with a no-arg constructor (not a record): Quarkus generates a streaming reflection-free deserializer
 * only for this shape, records fall back to binding from a {@code JsonNode} tree.
 */
public class Element {
    public String name;
    public int number;
    public int group;
}
