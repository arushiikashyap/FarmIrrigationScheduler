package com.farm.irrigation.repository;

import com.farm.irrigation.model.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface ScheduleRepository {
    void saveField(Field field);
    void saveRequest(IrrigationRequest request);
    void saveSlot(TimeSlot slot);
    void saveDailySupply(DailySupply supply);
    void saveAllocation(Allocation allocation);

    Map<Integer, Field> loadFields();
    List<TimeSlot> loadSlots();
    Map<LocalDate, DailySupply> loadSupplies();
    List<IrrigationRequest> loadRequests();
    List<Allocation> loadAllocations();
}
