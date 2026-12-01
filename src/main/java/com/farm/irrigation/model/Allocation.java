package com.farm.irrigation.model;

import com.farm.irrigation.exception.InvalidInputException;
import com.farm.irrigation.exception.SchedulingException;
import java.time.LocalDate;
import java.time.LocalTime;

public class Allocation {
    private final int allocationId;
    private final int requestId;
    private final int fieldId;
    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final double estimatedLitres;
    private int actualMinutes;
    private double actualLitres;
    private boolean completed;

    public Allocation(int allocationId, int requestId, int fieldId, LocalDate date,
                      LocalTime startTime, LocalTime endTime, double estimatedLitres) {
        this.allocationId = allocationId;
        this.requestId = requestId;
        this.fieldId = fieldId;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.estimatedLitres = estimatedLitres;
        this.completed = false;
    }

    public int getAllocationId() { return allocationId; }
    public int getRequestId() { return requestId; }
    public int getFieldId() { return fieldId; }
    public LocalDate getDate() { return date; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public double getEstimatedLitres() { return estimatedLitres; }
    public int getActualMinutes() { return actualMinutes; }
    public double getActualLitres() { return actualLitres; }
    public boolean isCompleted() { return completed; }

    public void recordActual(int minutes, double flowRate) {
        if (completed) {
            throw new SchedulingException("Actual duration already recorded for allocation " + allocationId + ".");
        }
        if (minutes < 0) {
            throw new InvalidInputException("Actual minutes cannot be negative.");
        }
        this.actualMinutes = minutes;
        this.actualLitres = minutes * flowRate;
        this.completed = true;
    }

    public void hydrateActual(int minutes, double litres, boolean completed) {
        this.actualMinutes = minutes;
        this.actualLitres = litres;
        this.completed = completed;
    }

    @Override
    public String toString() {
        return "Allocation " + allocationId + " | Field " + fieldId + " | " + date
                + " | " + startTime + "-" + endTime + " | Est: "
                + String.format("%.2f", estimatedLitres) + " L | "
                + (completed ? "Actual (" + actualMinutes + "m): " + String.format("%.2f", actualLitres) + " L" : "NOT COMPLETED");
    }
}
