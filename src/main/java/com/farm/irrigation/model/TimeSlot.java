package com.farm.irrigation.model;

import com.farm.irrigation.exception.InvalidInputException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

public class TimeSlot {
    private final int slotId;
    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private boolean booked;

    public TimeSlot(int slotId, LocalDate date, LocalTime startTime, LocalTime endTime) {
        if (slotId <= 0) {
            throw new InvalidInputException("Slot ID must be positive.");
        }
        if (date == null || startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new InvalidInputException("Please enter a valid date and time range (start time before end time).");
        }
        this.slotId = slotId;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.booked = false;
    }

    public int getSlotId() { return slotId; }
    public LocalDate getDate() { return date; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public boolean isBooked() { return booked; }
    public void setBooked(boolean booked) { this.booked = booked; }

    public long getDurationMinutes() {
        return Duration.between(startTime, endTime).toMinutes();
    }

    public boolean overlaps(TimeSlot other) {
        return date.equals(other.date)
                && startTime.isBefore(other.endTime)
                && other.startTime.isBefore(endTime);
    }

    @Override
    public String toString() {
        return slotId + " | " + date + " | " + startTime + " - " + endTime
                + " (" + getDurationMinutes() + " min) | " + (booked ? "BOOKED" : "AVAILABLE");
    }
}
