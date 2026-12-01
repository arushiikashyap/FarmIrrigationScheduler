package com.farm.irrigation.model;

import com.farm.irrigation.exception.InvalidInputException;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class IrrigationRequest {
    private final int requestId;
    private final int fieldId;
    private final LocalDate requestDate;
    private final int requestedMinutes;
    private final LocalDateTime createdAt;
    private RequestStatus status;

    public IrrigationRequest(int requestId, int fieldId, LocalDate requestDate, int requestedMinutes) {
        if (requestId <= 0 || fieldId <= 0) {
            throw new InvalidInputException("Request ID and Field ID must be positive.");
        }
        if (requestDate == null) {
            throw new InvalidInputException("Request date cannot be null.");
        }
        if (requestedMinutes <= 0) {
            throw new InvalidInputException("Requested duration must be greater than zero.");
        }
        this.requestId = requestId;
        this.fieldId = fieldId;
        this.requestDate = requestDate;
        this.requestedMinutes = requestedMinutes;
        this.createdAt = LocalDateTime.now();
        this.status = RequestStatus.PENDING;
    }

    public int getRequestId() { return requestId; }
    public int getFieldId() { return fieldId; }
    public LocalDate getRequestDate() { return requestDate; }
    public int getRequestedMinutes() { return requestedMinutes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }

    @Override
    public String toString() {
        return "Request " + requestId + " | Field " + fieldId + " | " + requestDate
                + " | " + requestedMinutes + " min | " + status;
    }
}
