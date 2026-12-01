package com.farm.irrigation.model;

import com.farm.irrigation.exception.InvalidInputException;
import com.farm.irrigation.exception.SchedulingException;
import java.time.LocalDate;

public class DailySupply {
    private final LocalDate date;
    private double limitLitres;
    private double usedLitres;

    public DailySupply(LocalDate date, double limitLitres) {
        if (date == null) {
            throw new InvalidInputException("Supply date cannot be null.");
        }
        if (limitLitres <= 0) {
            throw new InvalidInputException("Daily water limit must be positive.");
        }
        this.date = date;
        this.limitLitres = limitLitres;
        this.usedLitres = 0;
    }

    public LocalDate getDate() { return date; }
    public double getLimitLitres() { return limitLitres; }
    public double getUsedLitres() { return usedLitres; }
    public double getRemainingLitres() { return limitLitres - usedLitres; }

    public void setUsedLitres(double usedLitres) {
        if (usedLitres < 0) {
            throw new InvalidInputException("Used litres cannot be negative.");
        }
        this.usedLitres = usedLitres;
    }

    public boolean canSupply(double litres) {
        return litres > 0 && usedLitres + litres <= limitLitres;
    }

    public void consume(double litres) {
        if (!canSupply(litres)) {
            throw new SchedulingException("Daily water supply limit would be exceeded.");
        }
        usedLitres += litres;
    }

    public void adjust(double difference) {
        double updated = usedLitres + difference;
        if (updated < 0) {
            throw new SchedulingException("Updated water usage cannot be negative.");
        }
        usedLitres = updated;
    }
}
