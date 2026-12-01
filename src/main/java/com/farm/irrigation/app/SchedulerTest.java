package com.farm.irrigation.app;

import com.farm.irrigation.exception.InvalidInputException;
import com.farm.irrigation.exception.SchedulingException;
import com.farm.irrigation.model.*;
import com.farm.irrigation.repository.NoOpRepository;
import com.farm.irrigation.service.ScheduleService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class SchedulerTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        test1_negativeFieldArea();
        test2_overlappingTimeSlot();
        test3_priorityOrdering();
        test4_leastRecentlyIrrigated();
        test5_dailyWaterSupplyLimit();
        test6_slotContention();
        test7_duplicateActiveRequest();
        test8_actualUsageReconciliation();
        test9_missingDailySupply();

        System.out.println("\nTest Summary: " + passed + " PASSED, " + failed + " FAILED");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(boolean condition, String testName) {
        if (condition) {
            System.out.println("[PASS] " + testName);
            passed++;
        } else {
            System.out.println("[FAIL] " + testName);
            failed++;
        }
    }

    private static void test1_negativeFieldArea() {
        try {
            new Field(1, "BadField", -2.0, 500.0, Priority.HIGH, 10.0);
            check(false, "T1: Negative field area throws InvalidInputException");
        } catch (InvalidInputException e) {
            check(true, "T1: Negative field area throws InvalidInputException");
        }
    }

    private static void test2_overlappingTimeSlot() {
        ScheduleService svc = new ScheduleService(new NoOpRepository());
        LocalDate d = LocalDate.of(2026, 11, 27);
        svc.addTimeSlot(new TimeSlot(1, d, LocalTime.of(6, 0), LocalTime.of(8, 0)));
        try {
            svc.addTimeSlot(new TimeSlot(2, d, LocalTime.of(7, 0), LocalTime.of(9, 0)));
            check(false, "T2: Overlapping time slot throws SchedulingException");
        } catch (SchedulingException e) {
            check(true, "T2: Overlapping time slot throws SchedulingException");
        }
    }

    private static void test3_priorityOrdering() {
        ScheduleService svc = new ScheduleService(new NoOpRepository());
        LocalDate d = LocalDate.of(2026, 11, 27);
        svc.registerField(new Field(1, "LowF", 1.0, 500.0, Priority.LOW, 10.0));
        svc.registerField(new Field(2, "HighF", 1.0, 500.0, Priority.HIGH, 10.0));
        svc.addTimeSlot(new TimeSlot(1, d, LocalTime.of(6, 0), LocalTime.of(8, 0)));
        svc.addTimeSlot(new TimeSlot(2, d, LocalTime.of(8, 0), LocalTime.of(10, 0)));
        svc.setDailyLimit(new DailySupply(d, 5000.0));
        svc.createRequest(1, d, 30);
        svc.createRequest(2, d, 30);

        List<Allocation> allocs = svc.runRotation(d);
        check(allocs.size() == 2 && allocs.get(0).getFieldId() == 2,
                "T3: HIGH priority allocated before LOW priority");
    }

    private static void test4_leastRecentlyIrrigated() {
        ScheduleService svc = new ScheduleService(new NoOpRepository());
        LocalDate d1 = LocalDate.of(2026, 11, 26);
        LocalDate d2 = LocalDate.of(2026, 11, 27);
        svc.registerField(new Field(1, "F1", 1.0, 500.0, Priority.HIGH, 10.0));
        svc.registerField(new Field(2, "F2", 1.0, 500.0, Priority.HIGH, 10.0));

        svc.addTimeSlot(new TimeSlot(1, d1, LocalTime.of(6, 0), LocalTime.of(8, 0)));
        svc.setDailyLimit(new DailySupply(d1, 5000.0));
        svc.createRequest(1, d1, 30);
        svc.runRotation(d1);

        svc.addTimeSlot(new TimeSlot(2, d2, LocalTime.of(6, 0), LocalTime.of(8, 0)));
        svc.setDailyLimit(new DailySupply(d2, 5000.0));
        svc.createRequest(1, d2, 30);
        svc.createRequest(2, d2, 30);

        List<Allocation> allocs = svc.runRotation(d2);
        check(allocs.size() == 1 && allocs.get(0).getFieldId() == 2,
                "T4: Equal priority serves least-recently-irrigated field first");
    }

    private static void test5_dailyWaterSupplyLimit() {
        ScheduleService svc = new ScheduleService(new NoOpRepository());
        LocalDate d = LocalDate.of(2026, 11, 27);
        svc.registerField(new Field(1, "Big", 2.0, 1000.0, Priority.HIGH, 20.0));
        svc.registerField(new Field(2, "Small", 1.0, 500.0, Priority.MEDIUM, 10.0));
        svc.addTimeSlot(new TimeSlot(1, d, LocalTime.of(6, 0), LocalTime.of(9, 0)));
        svc.setDailyLimit(new DailySupply(d, 700.0));
        svc.createRequest(1, d, 60);
        svc.createRequest(2, d, 40);

        List<Allocation> allocs = svc.runRotation(d);
        check(allocs.size() == 1 && allocs.get(0).getFieldId() == 2,
                "T5: Skips request exceeding daily limit and allocates fitting request");
    }

    private static void test6_slotContention() {
        ScheduleService svc = new ScheduleService(new NoOpRepository());
        LocalDate d = LocalDate.of(2026, 11, 27);
        for (int i = 1; i <= 3; i++) {
            svc.registerField(new Field(i, "F" + i, 1.0, 500.0, Priority.HIGH, 10.0));
            svc.createRequest(i, d, 30);
        }
        svc.addTimeSlot(new TimeSlot(1, d, LocalTime.of(6, 0), LocalTime.of(7, 0)));
        svc.addTimeSlot(new TimeSlot(2, d, LocalTime.of(7, 0), LocalTime.of(8, 0)));
        svc.setDailyLimit(new DailySupply(d, 5000.0));

        List<Allocation> allocs = svc.runRotation(d);
        check(allocs.size() == 2 && svc.getPendingRequests().size() == 1,
                "T6: 3 requests for 2 slots allocates 2 and keeps 1 pending");
    }

    private static void test7_duplicateActiveRequest() {
        ScheduleService svc = new ScheduleService(new NoOpRepository());
        LocalDate d = LocalDate.of(2026, 11, 27);
        svc.registerField(new Field(1, "F1", 1.0, 500.0, Priority.HIGH, 10.0));
        svc.createRequest(1, d, 30);
        try {
            svc.createRequest(1, d, 45);
            check(false, "T7: Duplicate active request on same date throws SchedulingException");
        } catch (SchedulingException e) {
            check(true, "T7: Duplicate active request on same date throws SchedulingException");
        }
    }

    private static void test8_actualUsageReconciliation() {
        ScheduleService svc = new ScheduleService(new NoOpRepository());
        LocalDate d = LocalDate.of(2026, 11, 27);
        svc.registerField(new Field(1, "F1", 1.0, 500.0, Priority.HIGH, 10.0));
        svc.addTimeSlot(new TimeSlot(1, d, LocalTime.of(6, 0), LocalTime.of(8, 0)));
        svc.setDailyLimit(new DailySupply(d, 2000.0));
        svc.createRequest(1, d, 60);
        List<Allocation> allocs = svc.runRotation(d);
        svc.recordActual(allocs.get(0).getAllocationId(), 40);

        check(Math.abs(svc.getSupply(d).getUsedLitres() - 400.0) < 0.001,
                "T8: Recording 40 actual min adjusts daily used water to 400 L");
    }

    private static void test9_missingDailySupply() {
        ScheduleService svc = new ScheduleService(new NoOpRepository());
        LocalDate d = LocalDate.of(2026, 11, 27);
        try {
            svc.runRotation(d);
            check(false, "T9: Running rotation without daily limit throws SchedulingException");
        } catch (SchedulingException e) {
            check(true, "T9: Running rotation without daily limit throws SchedulingException");
        }
    }
}
