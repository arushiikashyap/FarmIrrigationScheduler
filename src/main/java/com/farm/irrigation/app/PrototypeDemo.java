package com.farm.irrigation.app;

import com.farm.irrigation.model.*;
import com.farm.irrigation.repository.NoOpRepository;
import com.farm.irrigation.service.ReportService;
import com.farm.irrigation.service.ScheduleService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class PrototypeDemo {
    public static void main(String[] args) throws InterruptedException {
        ScheduleService service = new ScheduleService(new NoOpRepository());
        ReportService reportService = new ReportService(service);
        LocalDate day = LocalDate.of(2026, 11, 27);

        service.registerField(new Field(101, "North Wheat Plot", 2.0, 1000.0, Priority.HIGH, 10.0));
        service.registerField(new Field(102, "South Paddy Plot", 1.5, 800.0, Priority.MEDIUM, 8.0));
        service.registerField(new Field(103, "East Fodder Strip", 1.0, 500.0, Priority.LOW, 6.0));

        service.addTimeSlot(new TimeSlot(1, day, LocalTime.of(6, 0), LocalTime.of(8, 0)));
        service.addTimeSlot(new TimeSlot(2, day, LocalTime.of(8, 0), LocalTime.of(10, 0)));
        service.setDailyLimit(new DailySupply(day, 3000.0));

        service.createRequest(103, day, 30);
        service.createRequest(102, day, 45);
        service.createRequest(101, day, 60);

        System.out.println("--- Pending Before Rotation ---");
        System.out.println(reportService.formatPending());

        System.out.println("--- Running Rotation ---");
        service.runRotation(day).forEach(a -> System.out.println("Allocated: " + a));

        System.out.println("--- Reconciling Allocation 1 (45 actual min vs 60 planned) ---");
        service.recordActual(1, 45);

        System.out.println("--- Weekly Report ---");
        System.out.println(reportService.formatWeekly(day));

        System.out.println("--- Concurrency Verification (8 threads registering 40 fields) ---");
        ScheduleService concService = new ScheduleService(new NoOpRepository());
        AtomicInteger idGen = new AtomicInteger(500);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int i = 0; i < 40; i++) {
            final int idx = i;
            pool.submit(() -> {
                int id = idGen.incrementAndGet();
                concService.registerField(new Field(id, "Plot-" + idx, 1.0, 400.0, Priority.MEDIUM, 5.0));
            });
        }
        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("Concurrent fields registered cleanly: " + concService.getFields().size());
    }
}
