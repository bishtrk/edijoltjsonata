package com.example.edi.demo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class SeededMappingRegistry {

    public static class Mapping {
        private final List<Object> joltSpec; // JOLT spec as List of operations
        private final String jsonataExpr;

        public Mapping(List<Object> joltSpec, String jsonataExpr) {
            this.joltSpec = joltSpec;
            this.jsonataExpr = jsonataExpr;
        }

        public List<Object> getJoltSpec() { return joltSpec; }
        public String getJsonataExpr() { return jsonataExpr; }
    }

    private final Map<String, Mapping> byKey = new HashMap<>();

    public void put(String partner, String type, Mapping mapping) {
        byKey.put(key(partner, type), mapping);
    }

    public Mapping get(String partner, String type) {
        return byKey.get(key(partner, type));
    }

    private static String key(String partner, String type) {
        return Objects.requireNonNull(partner) + "|" + Objects.requireNonNull(type);
    }
}

