package com.farm.irrigation.repository;

import com.farm.irrigation.model.*;
import java.time.LocalDate;
import java.util.*;

public class NoOpRepository implements ScheduleRepository {
    @Override public void saveField(Field field) {}
    @Override public void saveRequest(IrrigationRequest request) {}
    @Override public void saveSlot(TimeSlot slot) {}
    @Override public void saveDailySupply(DailySupply supply) {}
    @Override public void saveAllocation(Allocation allocation) {}

    @Override public Map<Integer, Field> loadFields() { return new LinkedHashMap<>(); }
    @Override public List<TimeSlot> loadSlots() { return new ArrayList<>(); }
    @Override public Map<LocalDate, DailySupply> loadSupplies() { return new LinkedHashMap<>(); }
    @Override public List<IrrigationRequest> loadRequests() { return new ArrayList<>(); }
    @Override public List<Allocation> loadAllocations() { return new ArrayList<>(); }
}
