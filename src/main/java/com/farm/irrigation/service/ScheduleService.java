package com.farm.irrigation.service;

import com.farm.irrigation.exception.InvalidInputException;
import com.farm.irrigation.exception.SchedulingException;
import com.farm.irrigation.model.*;
import com.farm.irrigation.repository.NoOpRepository;
import com.farm.irrigation.repository.ScheduleRepository;
import com.farm.irrigation.util.RotationComparator;

import java.io.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class ScheduleService {
    private final Map<Integer, Field> fields = new LinkedHashMap<>();
    private final Map<Integer, LocalDate> lastIrrigated = new HashMap<>();
    private final List<TimeSlot> slots = new ArrayList<>();
    private final Map<LocalDate, DailySupply> supplies = new HashMap<>();
    private final Queue<IrrigationRequest> pendingRequests = new LinkedList<>();
    private final List<IrrigationRequest> allRequests = new ArrayList<>();
    private final List<Allocation> allocations = new ArrayList<>();
    private final ScheduleRepository repository;

    private final AtomicInteger nextRequestId = new AtomicInteger(1);
    private final AtomicInteger nextAllocationId = new AtomicInteger(1);

    public ScheduleService(ScheduleRepository repository) {
        this.repository = (repository != null) ? repository : new NoOpRepository();
    }

    public synchronized void loadFromRepository() {
        fields.clear();
        slots.clear();
        supplies.clear();
        pendingRequests.clear();
        allRequests.clear();
        allocations.clear();
        lastIrrigated.clear();

        fields.putAll(repository.loadFields());
        slots.addAll(repository.loadSlots());
        slots.sort(Comparator.comparing(TimeSlot::getDate).thenComparing(TimeSlot::getStartTime));
        supplies.putAll(repository.loadSupplies());

        int maxReqId = 0;
        for (IrrigationRequest req : repository.loadRequests()) {
            allRequests.add(req);
            if (req.getStatus() == RequestStatus.PENDING) {
                pendingRequests.add(req);
            }
            if (req.getRequestId() > maxReqId) {
                maxReqId = req.getRequestId();
            }
        }
        nextRequestId.set(maxReqId + 1);

        int maxAllocId = 0;
        for (Allocation alloc : repository.loadAllocations()) {
            allocations.add(alloc);
            LocalDate prev = lastIrrigated.get(alloc.getFieldId());
            if (prev == null || alloc.getDate().isAfter(prev)) {
                lastIrrigated.put(alloc.getFieldId(), alloc.getDate());
            }
            if (alloc.getAllocationId() > maxAllocId) {
                maxAllocId = alloc.getAllocationId();
            }
        }
        nextAllocationId.set(maxAllocId + 1);
    }

    public synchronized void registerField(Field field) {
        if (field == null) {
            throw new InvalidInputException("Field object cannot be null.");
        }
        if (fields.containsKey(field.getFieldId())) {
            throw new SchedulingException("Field ID " + field.getFieldId() + " already exists.");
        }
        fields.put(field.getFieldId(), field);
        repository.saveField(field);
    }

    public synchronized void addTimeSlot(TimeSlot slot) {
        if (slot == null) {
            throw new InvalidInputException("TimeSlot cannot be null.");
        }
        for (TimeSlot existing : slots) {
            if (existing.overlaps(slot)) {
                throw new SchedulingException("Time slot " + slot.getStartTime() + "-" + slot.getEndTime()
                        + " on " + slot.getDate() + " overlaps with existing slot " + existing.getSlotId() + ".");
            }
        }
        slots.add(slot);
        slots.sort(Comparator.comparing(TimeSlot::getDate).thenComparing(TimeSlot::getStartTime));
        repository.saveSlot(slot);
    }

    public synchronized void setDailyLimit(DailySupply supply) {
        if (supply == null) {
            throw new InvalidInputException("DailySupply cannot be null.");
        }
        DailySupply existing = supplies.get(supply.getDate());
        if (existing != null && existing.getUsedLitres() > supply.getLimitLitres()) {
            throw new SchedulingException("New limit (" + supply.getLimitLitres()
                    + " L) is less than already used water (" + existing.getUsedLitres() + " L).");
        }
        if (existing != null) {
            supply.setUsedLitres(existing.getUsedLitres());
        }
        supplies.put(supply.getDate(), supply);
        repository.saveDailySupply(supply);
    }

    public synchronized IrrigationRequest createRequest(int fieldId, LocalDate date, int minutes) {
        if (!fields.containsKey(fieldId)) {
            throw new SchedulingException("Field ID " + fieldId + " not found. Register the field first.");
        }
        if (date == null) {
            throw new InvalidInputException("Request date cannot be null.");
        }
        for (IrrigationRequest request : allRequests) {
            if (request.getFieldId() == fieldId && request.getRequestDate().equals(date)
                    && request.getStatus() != RequestStatus.COMPLETED
                    && request.getStatus() != RequestStatus.REJECTED) {
                throw new SchedulingException("An active request already exists for Field "
                        + fieldId + " on " + date + ".");
            }
        }
        IrrigationRequest request = new IrrigationRequest(nextRequestId.getAndIncrement(), fieldId, date, minutes);
        pendingRequests.add(request);
        allRequests.add(request);
        repository.saveRequest(request);
        return request;
    }

    public synchronized List<Allocation> runRotation(LocalDate date) {
        if (date == null) {
            throw new InvalidInputException("Schedule date cannot be null.");
        }
        DailySupply supply = supplies.get(date);
        if (supply == null) {
            throw new SchedulingException("Set the daily water limit for " + date + " before running rotation.");
        }

        PriorityQueue<IrrigationRequest> queue =
                new PriorityQueue<>(new RotationComparator(fields, lastIrrigated));
        List<IrrigationRequest> remaining = new ArrayList<>();
        while (!pendingRequests.isEmpty()) {
            IrrigationRequest request = pendingRequests.poll();
            if (request.getRequestDate().equals(date) && request.getStatus() == RequestStatus.PENDING) {
                queue.add(request);
            } else {
                remaining.add(request);
            }
        }
        pendingRequests.addAll(remaining);

        List<Allocation> created = new ArrayList<>();
        while (!queue.isEmpty()) {
            IrrigationRequest request = queue.poll();
            Field field = fields.get(request.getFieldId());
            double litres = field.getFlowRate() * request.getRequestedMinutes();

            TimeSlot freeSlot = findFreeSlot(date, request.getRequestedMinutes());
            if (freeSlot == null || !supply.canSupply(litres)) {
                pendingRequests.add(request);
                continue;
            }

            freeSlot.setBooked(true);
            supply.consume(litres);
            request.setStatus(RequestStatus.ALLOCATED);
            Allocation allocation = new Allocation(nextAllocationId.getAndIncrement(), request.getRequestId(),
                    field.getFieldId(), date, freeSlot.getStartTime(),
                    freeSlot.getStartTime().plusMinutes(request.getRequestedMinutes()), litres);
            allocations.add(allocation);
            created.add(allocation);
            lastIrrigated.put(field.getFieldId(), date);

            repository.saveSlot(freeSlot);
            repository.saveDailySupply(supply);
            repository.saveRequest(request);
            repository.saveAllocation(allocation);
        }
        return created;
    }

    private TimeSlot findFreeSlot(LocalDate date, int requiredMinutes) {
        for (TimeSlot slot : slots) {
            if (slot.getDate().equals(date) && !slot.isBooked()
                    && slot.getDurationMinutes() >= requiredMinutes) {
                return slot;
            }
        }
        return null;
    }

    public synchronized void recordActual(int allocationId, int actualMinutes) {
        Allocation allocation = null;
        for (Allocation item : allocations) {
            if (item.getAllocationId() == allocationId) {
                allocation = item;
                break;
            }
        }
        if (allocation == null) {
            throw new SchedulingException("Allocation ID " + allocationId + " not found.");
        }
        if (allocation.isCompleted()) {
            throw new SchedulingException("Actual duration already recorded for allocation " + allocationId + ".");
        }
        if (actualMinutes < 0) {
            throw new InvalidInputException("Actual irrigation minutes cannot be negative.");
        }

        Field field = fields.get(allocation.getFieldId());
        DailySupply supply = supplies.get(allocation.getDate());
        double oldEstimate = allocation.getEstimatedLitres();
        double newActual = actualMinutes * field.getFlowRate();

        if (supply != null) {
            supply.adjust(newActual - oldEstimate);
            repository.saveDailySupply(supply);
        }
        allocation.recordActual(actualMinutes, field.getFlowRate());

        for (IrrigationRequest request : allRequests) {
            if (request.getRequestId() == allocation.getRequestId()) {
                request.setStatus(RequestStatus.COMPLETED);
                repository.saveRequest(request);
                break;
            }
        }
        repository.saveAllocation(allocation);
    }

    public synchronized int importFieldsFromCsv(String csvFilePath) throws IOException {
        int count = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(csvFilePath))) {
            String line;
            int lineNum = 0;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                if (lineNum == 1 && trimmed.toLowerCase().startsWith("field_id")) continue;

                String[] parts = trimmed.split(",");
                if (parts.length != 6) {
                    throw new InvalidInputException("Invalid CSV format at line " + lineNum
                            + ". Expected: field_id,name,area_ha,water_req_per_ha,priority,flow_rate_lpm");
                }
                int id = Integer.parseInt(parts[0].trim());
                String name = parts[1].trim();
                double area = Double.parseDouble(parts[2].trim());
                double req = Double.parseDouble(parts[3].trim());
                Priority priority = Priority.fromString(parts[4].trim());
                double flow = Double.parseDouble(parts[5].trim());

                registerField(new Field(id, name, area, req, priority, flow));
                count++;
            }
        }
        return count;
    }

    public synchronized Map<Integer, Field> getFieldsMap() {
        return Collections.unmodifiableMap(fields);
    }

    public synchronized Map<Integer, LocalDate> getLastIrrigatedMap() {
        return Collections.unmodifiableMap(lastIrrigated);
    }

    public synchronized List<Field> getFields() {
        return new ArrayList<>(fields.values());
    }

    public synchronized List<TimeSlot> getSlots() {
        return new ArrayList<>(slots);
    }

    public synchronized List<IrrigationRequest> getPendingRequests() {
        List<IrrigationRequest> sortedPending = new ArrayList<>(pendingRequests);
        sortedPending.sort(new RotationComparator(fields, lastIrrigated));
        return sortedPending;
    }

    public synchronized List<Allocation> getAllocations() {
        return new ArrayList<>(allocations);
    }

    public synchronized DailySupply getSupply(LocalDate date) {
        return supplies.get(date);
    }
}
