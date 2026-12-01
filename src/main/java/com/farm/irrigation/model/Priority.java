package com.farm.irrigation.model;

import com.farm.irrigation.exception.InvalidInputException;

public enum Priority {
    HIGH(1), MEDIUM(2), LOW(3);

    private final int rank;

    Priority(int rank) {
        this.rank = rank;
    }

    public int getRank() {
        return rank;
    }

    public static Priority fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidInputException("Priority cannot be empty (use HIGH, MEDIUM, or LOW).");
        }
        try {
            return Priority.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new InvalidInputException("Invalid priority '" + value + "'. Use HIGH, MEDIUM, or LOW.");
        }
    }
}
