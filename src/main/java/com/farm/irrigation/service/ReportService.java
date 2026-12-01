package com.farm.irrigation.service;

import com.farm.irrigation.model.*;
import com.farm.irrigation.util.RotationComparator;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class ReportService {
    private final ScheduleService service;

    public ReportService(ScheduleService service) {
        this.service = service;
    }

    public String formatFieldSchedule(int fieldId) {
        List<Allocation> fieldAllocations = service.getAllocations().stream()
                .filter(a -> a.getFieldId() == fieldId)
                .sorted(Comparator.comparing(Allocation::getDate).thenComparing(Allocation::getStartTime))
                .collect(Collectors.toList());

        if (fieldAllocations.isEmpty()) {
            return "No schedule found for Field ID " + fieldId + ".";
        }
        return fieldAllocations.stream()
                .map(Allocation::toString)
                .collect(Collectors.joining("\n"));
    }

    public String formatPending() {
        List<IrrigationRequest> pending = service.getPendingRequests().stream()
                .filter(r -> r.getStatus() == RequestStatus.PENDING)
                .sorted(new RotationComparator(service.getFieldsMap(), service.getLastIrrigatedMap()))
                .collect(Collectors.toList());

        if (pending.isEmpty()) {
            return "No pending requests.";
        }
        return pending.stream()
                .map(IrrigationRequest::toString)
                .collect(Collectors.joining("\n"));
    }

    public String formatWeekly(LocalDate startDate) {
        LocalDate endDate = startDate.plusDays(6);
        Map<Integer, Double> totals = service.getAllocations().stream()
                .filter(a -> !a.getDate().isBefore(startDate) && !a.getDate().isAfter(endDate))
                .collect(Collectors.groupingBy(
                        Allocation::getFieldId,
                        Collectors.summingDouble(a -> a.isCompleted() ? a.getActualLitres() : a.getEstimatedLitres())
                ));

        StringBuilder sb = new StringBuilder();
        sb.append("\nWEEKLY WATER CONSUMPTION (").append(startDate).append(" to ").append(endDate).append(")\n");
        if (totals.isEmpty()) {
            sb.append("No allocations found for this 7-day window.\n");
        } else {
            double grandTotal = 0.0;
            for (Map.Entry<Integer, Double> entry : totals.entrySet()) {
                Field field = service.getFieldsMap().get(entry.getKey());
                double used = entry.getValue();
                grandTotal += used;
                if (field != null) {
                    double target = field.getWeeklyTargetLitres();
                    double pct = target > 0 ? (used / target) * 100.0 : 0.0;
                    sb.append(String.format("Field %d (%s): %.2f L used / %.2f L weekly target (%.1f%%)%n",
                            field.getFieldId(), field.getFieldName(), used, target, pct));
                } else {
                    sb.append(String.format("Field %d: %.2f L used%n", entry.getKey(), used));
                }
            }
            sb.append(String.format("Total Weekly Water Used: %.2f L%n", grandTotal));
        }
        return sb.toString();
    }

    public Map<Priority, Long> allocationsByPriority() {
        Map<Integer, Field> fieldMap = service.getFieldsMap();
        return service.getAllocations().stream()
                .map(a -> fieldMap.get(a.getFieldId()))
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(
                        Field::getPriority,
                        () -> new EnumMap<>(Priority.class),
                        Collectors.counting()
                ));
    }

    public void exportWeeklyReportToCsv(LocalDate startDate, String outputCsvPath) throws IOException {
        LocalDate endDate = startDate.plusDays(6);
        Map<Integer, Double> totals = service.getAllocations().stream()
                .filter(a -> !a.getDate().isBefore(startDate) && !a.getDate().isAfter(endDate))
                .collect(Collectors.groupingBy(
                        Allocation::getFieldId,
                        Collectors.summingDouble(a -> a.isCompleted() ? a.getActualLitres() : a.getEstimatedLitres())
                ));

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputCsvPath))) {
            writer.write("field_id,field_name,priority,week_start,week_end,used_litres,weekly_target_litres,utilization_pct");
            writer.newLine();
            for (Map.Entry<Integer, Double> entry : totals.entrySet()) {
                Field field = service.getFieldsMap().get(entry.getKey());
                double used = entry.getValue();
                String name = (field != null) ? field.getFieldName() : "Unknown";
                String prio = (field != null) ? field.getPriority().name() : "N/A";
                double target = (field != null) ? field.getWeeklyTargetLitres() : 0.0;
                double pct = target > 0 ? (used / target) * 100.0 : 0.0;
                writer.write(String.format(Locale.US, "%d,%s,%s,%s,%s,%.2f,%.2f,%.2f",
                        entry.getKey(), name, prio, startDate, endDate, used, target, pct));
                writer.newLine();
            }
        }
    }
}
