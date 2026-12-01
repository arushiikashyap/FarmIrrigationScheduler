package com.farm.irrigation.util;

import com.farm.irrigation.model.Field;
import com.farm.irrigation.model.IrrigationRequest;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Map;

public class RotationComparator implements Comparator<IrrigationRequest> {
    private final Map<Integer, Field> fields;
    private final Map<Integer, LocalDate> lastIrrigated;

    public RotationComparator(Map<Integer, Field> fields, Map<Integer, LocalDate> lastIrrigated) {
        this.fields = fields;
        this.lastIrrigated = lastIrrigated;
    }

    @Override
    public int compare(IrrigationRequest first, IrrigationRequest second) {
        Field field1 = fields.get(first.getFieldId());
        Field field2 = fields.get(second.getFieldId());

        int priorityResult = Integer.compare(
                field1.getPriority().getRank(), field2.getPriority().getRank());
        if (priorityResult != 0) return priorityResult;

        LocalDate date1 = lastIrrigated.getOrDefault(first.getFieldId(), LocalDate.MIN);
        LocalDate date2 = lastIrrigated.getOrDefault(second.getFieldId(), LocalDate.MIN);
        int rotationResult = date1.compareTo(date2);
        if (rotationResult != 0) return rotationResult;

        int arrivalResult = first.getCreatedAt().compareTo(second.getCreatedAt());
        if (arrivalResult != 0) return arrivalResult;

        return Integer.compare(first.getRequestId(), second.getRequestId());
    }
}
