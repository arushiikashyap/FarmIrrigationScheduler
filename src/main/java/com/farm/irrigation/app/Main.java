package com.farm.irrigation.app;

import com.farm.irrigation.exception.InvalidInputException;
import com.farm.irrigation.exception.RepositoryException;
import com.farm.irrigation.exception.SchedulingException;
import com.farm.irrigation.model.*;
import com.farm.irrigation.repository.JdbcScheduleRepository;
import com.farm.irrigation.repository.NoOpRepository;
import com.farm.irrigation.repository.ScheduleRepository;
import com.farm.irrigation.service.ReportService;
import com.farm.irrigation.service.ScheduleService;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final Scanner input = new Scanner(System.in);
    private static ScheduleService service;
    private static ReportService reportService;

    public static void main(String[] args) {
        ScheduleRepository repository;
        boolean dbConnected = false;
        try {
            JdbcScheduleRepository jdbcRepo = new JdbcScheduleRepository();
            jdbcRepo.loadFields();
            repository = jdbcRepo;
            dbConnected = true;
            System.out.println("MySQL connection successful. Loaded existing records from database.");
        } catch (RepositoryException e) {
            repository = new NoOpRepository();
            System.out.println("MySQL not connected. Running in in-memory mode.");
            System.out.println("Details: " + e.getMessage());
        }

        service = new ScheduleService(repository);
        reportService = new ReportService(service);
        if (dbConnected) {
            try {
                service.loadFromRepository();
            } catch (RepositoryException e) {
                System.out.println("Warning while hydrating state: " + e.getMessage());
            }
        }

        boolean running = true;
        while (running) {
            showMenu();
            try {
                int choice = readInt("Enter choice: ");
                switch (choice) {
                    case 1: registerField(); break;
                    case 2: addSlot(); break;
                    case 3: setDailyLimit(); break;
                    case 4: createRequest(); break;
                    case 5: runRotation(); break;
                    case 6: recordActual(); break;
                    case 7: viewFields(); break;
                    case 8: viewPending(); break;
                    case 9: viewSchedule(); break;
                    case 10: weeklyReport(); break;
                    case 11: importFieldsCsv(); break;
                    case 12: exportWeeklyCsv(); break;
                    case 0:
                        running = false;
                        System.out.println("Exiting Farm Irrigation Rotation Scheduler. Goodbye!");
                        break;
                    default:
                        System.out.println("Invalid menu choice. Please select a valid option.");
                }
            } catch (InvalidInputException | SchedulingException | RepositoryException e) {
                System.out.println("Operation failed: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("File I/O error: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("Unexpected error: " + e.getMessage());
            }
        }
    }

    private static void showMenu() {
        System.out.println("\n====================================================");
        System.out.println("        FARM IRRIGATION ROTATION SCHEDULER");
        System.out.println("====================================================");
        System.out.println("1. Register agricultural field");
        System.out.println("2. Add irrigation time slot");
        System.out.println("3. Set daily water supply limit");
        System.out.println("4. Create irrigation request");
        System.out.println("5. Run rotation scheduler");
        System.out.println("6. Record actual irrigation duration");
        System.out.println("7. View all fields");
        System.out.println("8. View pending requests (in rotation order)");
        System.out.println("9. View field-wise schedule");
        System.out.println("10. Weekly water consumption report");
        System.out.println("11. Import fields from CSV file");
        System.out.println("12. Export weekly report to CSV file");
        System.out.println("0. Exit");
    }

    private static void registerField() {
        int id = readInt("Field ID: ");
        System.out.print("Field name: ");
        String name = input.nextLine();
        double area = readDouble("Area (ha): ");
        double waterReq = readDouble("Weekly water need (L/ha): ");
        System.out.print("Priority (HIGH/MEDIUM/LOW): ");
        Priority priority = Priority.fromString(input.nextLine());
        double flow = readDouble("Water flow rate (L/min): ");
        service.registerField(new Field(id, name, area, waterReq, priority, flow));
        System.out.println("Field registered successfully.");
    }

    private static void addSlot() {
        int id = readInt("Slot ID: ");
        LocalDate date = readDate("Date (YYYY-MM-DD): ");
        LocalTime start = readTime("Start time (HH:MM): ");
        LocalTime end = readTime("End time (HH:MM): ");
        service.addTimeSlot(new TimeSlot(id, date, start, end));
        System.out.println("Time slot added successfully.");
    }

    private static void setDailyLimit() {
        LocalDate date = readDate("Date (YYYY-MM-DD): ");
        double limit = readDouble("Available water (litres): ");
        service.setDailyLimit(new DailySupply(date, limit));
        System.out.println("Daily water limit saved.");
    }

    private static void createRequest() {
        int fieldId = readInt("Field ID: ");
        LocalDate date = readDate("Request date (YYYY-MM-DD): ");
        int minutes = readInt("Required irrigation duration (minutes): ");
        IrrigationRequest request = service.createRequest(fieldId, date, minutes);
        System.out.println("Request created: " + request);
    }

    private static void runRotation() {
        LocalDate date = readDate("Schedule date (YYYY-MM-DD): ");
        List<Allocation> result = service.runRotation(date);
        if (result.isEmpty()) {
            System.out.println("No requests could be allocated. Check available slots and daily water limit.");
        } else {
            for (Allocation allocation : result) {
                System.out.println("ALLOCATED: " + allocation);
            }
        }
    }

    private static void recordActual() {
        int id = readInt("Allocation ID: ");
        int minutes = readInt("Actual irrigation minutes: ");
        service.recordActual(id, minutes);
        System.out.println("Actual duration and water usage reconciled.");
    }

    private static void viewFields() {
        List<Field> list = service.getFields();
        if (list.isEmpty()) {
            System.out.println("No fields registered.");
            return;
        }
        for (Field field : list) {
            System.out.println(field);
        }
    }

    private static void viewPending() {
        System.out.println(reportService.formatPending());
    }

    private static void viewSchedule() {
        int fieldId = readInt("Field ID: ");
        System.out.println(reportService.formatFieldSchedule(fieldId));
    }

    private static void weeklyReport() {
        LocalDate start = readDate("Week start date (YYYY-MM-DD): ");
        System.out.println(reportService.formatWeekly(start));
    }

    private static void importFieldsCsv() throws IOException {
        System.out.print("CSV file path (e.g., data/sample_fields.csv): ");
        String path = input.nextLine().trim();
        int imported = service.importFieldsFromCsv(path);
        System.out.println("Imported " + imported + " field(s) from " + path);
    }

    private static void exportWeeklyCsv() throws IOException {
        LocalDate start = readDate("Week start date (YYYY-MM-DD): ");
        System.out.print("Output CSV file path (e.g., weekly_report.csv): ");
        String path = input.nextLine().trim();
        reportService.exportWeeklyReportToCsv(start, path);
        System.out.println("Weekly report exported to " + path);
    }

    private static int readInt(String message) {
        System.out.print(message);
        try {
            return Integer.parseInt(input.nextLine().trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Please enter a valid whole number.");
        }
    }

    private static double readDouble(String message) {
        System.out.print(message);
        try {
            return Double.parseDouble(input.nextLine().trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Please enter a valid numeric value.");
        }
    }

    private static LocalDate readDate(String message) {
        System.out.print(message);
        try {
            return LocalDate.parse(input.nextLine().trim());
        } catch (Exception e) {
            throw new InvalidInputException("Please enter a valid date in YYYY-MM-DD format.");
        }
    }

    private static LocalTime readTime(String message) {
        System.out.print(message);
        try {
            return LocalTime.parse(input.nextLine().trim());
        } catch (Exception e) {
            throw new InvalidInputException("Please enter a valid time in HH:MM format.");
        }
    }
}
