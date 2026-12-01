package com.farm.irrigation.model;

import com.farm.irrigation.exception.InvalidInputException;

public class Field {
    private final int fieldId;
    private final String fieldName;
    private final double area;
    private final double waterRequirement;
    private final Priority priority;
    private final double flowRate;

    public Field(int fieldId, String fieldName, double area,
                 double waterRequirement, Priority priority, double flowRate) {
        if (fieldId <= 0) {
            throw new InvalidInputException("Field ID must be positive.");
        }
        if (fieldName == null || fieldName.trim().isEmpty()) {
            throw new InvalidInputException("Field name cannot be empty.");
        }
        if (area <= 0 || waterRequirement <= 0 || flowRate <= 0) {
            throw new InvalidInputException("Area, water requirement, and flow rate must be positive.");
        }
        if (priority == null) {
            throw new InvalidInputException("Priority cannot be null.");
        }
        this.fieldId = fieldId;
        this.fieldName = fieldName.trim();
        this.area = area;
        this.waterRequirement = waterRequirement;
        this.priority = priority;
        this.flowRate = flowRate;
    }

    public int getFieldId() { return fieldId; }
    public String getFieldName() { return fieldName; }
    public double getArea() { return area; }
    public double getWaterRequirement() { return waterRequirement; }
    public Priority getPriority() { return priority; }
    public double getFlowRate() { return flowRate; }

    public double getWeeklyTargetLitres() {
        return area * waterRequirement;
    }

    @Override
    public String toString() {
        return fieldId + " | " + fieldName + " | " + area + " ha | Target: "
                + String.format("%.2f", getWeeklyTargetLitres()) + " L ("
                + waterRequirement + " L/ha) | " + priority + " | " + flowRate + " L/min";
    }
}
