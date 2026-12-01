package com.farm.irrigation.repository;

import com.farm.irrigation.exception.RepositoryException;
import com.farm.irrigation.model.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class JdbcScheduleRepository implements ScheduleRepository {

    @Override
    public void saveField(Field field) {
        String sql = "INSERT INTO fields(field_id, field_name, area_acres, water_requirement, priority, flow_rate) "
                + "VALUES(?,?,?,?,?,?) ON DUPLICATE KEY UPDATE field_name=VALUES(field_name), "
                + "area_acres=VALUES(area_acres), water_requirement=VALUES(water_requirement), "
                + "priority=VALUES(priority), flow_rate=VALUES(flow_rate)";
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, field.getFieldId());
            ps.setString(2, field.getFieldName());
            ps.setDouble(3, field.getArea());
            ps.setDouble(4, field.getWaterRequirement());
            ps.setString(5, field.getPriority().name());
            ps.setDouble(6, field.getFlowRate());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save field " + field.getFieldId(), e);
        }
    }

    @Override
    public void saveRequest(IrrigationRequest request) {
        String sql = "INSERT INTO irrigation_requests(request_id, field_id, request_date, requested_minutes, status) "
                + "VALUES(?,?,?,?,?) ON DUPLICATE KEY UPDATE status=VALUES(status)";
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, request.getRequestId());
            ps.setInt(2, request.getFieldId());
            ps.setDate(3, java.sql.Date.valueOf(request.getRequestDate()));
            ps.setInt(4, request.getRequestedMinutes());
            ps.setString(5, request.getStatus().name());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save request " + request.getRequestId(), e);
        }
    }

    @Override
    public void saveSlot(TimeSlot slot) {
        String sql = "INSERT INTO time_slots(slot_id, slot_date, start_time, end_time, booked) "
                + "VALUES(?,?,?,?,?) ON DUPLICATE KEY UPDATE booked=VALUES(booked)";
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, slot.getSlotId());
            ps.setDate(2, java.sql.Date.valueOf(slot.getDate()));
            ps.setTime(3, java.sql.Time.valueOf(slot.getStartTime()));
            ps.setTime(4, java.sql.Time.valueOf(slot.getEndTime()));
            ps.setBoolean(5, slot.isBooked());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save slot " + slot.getSlotId(), e);
        }
    }

    @Override
    public void saveDailySupply(DailySupply supply) {
        String sql = "INSERT INTO daily_supply(supply_date, water_limit, used_litres) VALUES(?,?,?) "
                + "ON DUPLICATE KEY UPDATE water_limit=VALUES(water_limit), used_litres=VALUES(used_litres)";
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(supply.getDate()));
            ps.setDouble(2, supply.getLimitLitres());
            ps.setDouble(3, supply.getUsedLitres());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save daily supply for " + supply.getDate(), e);
        }
    }

    @Override
    public void saveAllocation(Allocation allocation) {
        String sql = "INSERT INTO allocations(allocation_id, request_id, field_id, alloc_date, start_time, "
                + "end_time, estimated_litres, actual_minutes, actual_litres, completed) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE actual_minutes=VALUES(actual_minutes), "
                + "actual_litres=VALUES(actual_litres), completed=VALUES(completed)";
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, allocation.getAllocationId());
            ps.setInt(2, allocation.getRequestId());
            ps.setInt(3, allocation.getFieldId());
            ps.setDate(4, java.sql.Date.valueOf(allocation.getDate()));
            ps.setTime(5, java.sql.Time.valueOf(allocation.getStartTime()));
            ps.setTime(6, java.sql.Time.valueOf(allocation.getEndTime()));
            ps.setDouble(7, allocation.getEstimatedLitres());
            ps.setInt(8, allocation.getActualMinutes());
            ps.setDouble(9, allocation.getActualLitres());
            ps.setBoolean(10, allocation.isCompleted());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save allocation " + allocation.getAllocationId(), e);
        }
    }

    @Override
    public Map<Integer, Field> loadFields() {
        Map<Integer, Field> map = new LinkedHashMap<>();
        String sql = "SELECT field_id, field_name, area_acres, water_requirement, priority, flow_rate FROM fields";
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Field f = new Field(
                        rs.getInt("field_id"),
                        rs.getString("field_name"),
                        rs.getDouble("area_acres"),
                        rs.getDouble("water_requirement"),
                        Priority.fromString(rs.getString("priority")),
                        rs.getDouble("flow_rate")
                );
                map.put(f.getFieldId(), f);
            }
            return map;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load fields from MySQL", e);
        }
    }

    @Override
    public List<TimeSlot> loadSlots() {
        List<TimeSlot> list = new ArrayList<>();
        String sql = "SELECT slot_id, slot_date, start_time, end_time, booked FROM time_slots ORDER BY slot_date, start_time";
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                TimeSlot s = new TimeSlot(
                        rs.getInt("slot_id"),
                        rs.getDate("slot_date").toLocalDate(),
                        rs.getTime("start_time").toLocalTime(),
                        rs.getTime("end_time").toLocalTime()
                );
                s.setBooked(rs.getBoolean("booked"));
                list.add(s);
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load time slots from MySQL", e);
        }
    }

    @Override
    public Map<LocalDate, DailySupply> loadSupplies() {
        Map<LocalDate, DailySupply> map = new LinkedHashMap<>();
        String sql = "SELECT supply_date, water_limit, used_litres FROM daily_supply";
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                DailySupply ds = new DailySupply(
                        rs.getDate("supply_date").toLocalDate(),
                        rs.getDouble("water_limit")
                );
                ds.setUsedLitres(rs.getDouble("used_litres"));
                map.put(ds.getDate(), ds);
            }
            return map;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load daily supply records from MySQL", e);
        }
    }

    @Override
    public List<IrrigationRequest> loadRequests() {
        List<IrrigationRequest> list = new ArrayList<>();
        String sql = "SELECT request_id, field_id, request_date, requested_minutes, status FROM irrigation_requests ORDER BY request_id";
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                IrrigationRequest req = new IrrigationRequest(
                        rs.getInt("request_id"),
                        rs.getInt("field_id"),
                        rs.getDate("request_date").toLocalDate(),
                        rs.getInt("requested_minutes")
                );
                req.setStatus(RequestStatus.valueOf(rs.getString("status")));
                list.add(req);
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load irrigation requests from MySQL", e);
        }
    }

    @Override
    public List<Allocation> loadAllocations() {
        List<Allocation> list = new ArrayList<>();
        String sql = "SELECT allocation_id, request_id, field_id, alloc_date, start_time, end_time, "
                + "estimated_litres, actual_minutes, actual_litres, completed FROM allocations ORDER BY allocation_id";
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Allocation alloc = new Allocation(
                        rs.getInt("allocation_id"),
                        rs.getInt("request_id"),
                        rs.getInt("field_id"),
                        rs.getDate("alloc_date").toLocalDate(),
                        rs.getTime("start_time").toLocalTime(),
                        rs.getTime("end_time").toLocalTime(),
                        rs.getDouble("estimated_litres")
                );
                alloc.hydrateActual(
                        rs.getInt("actual_minutes"),
                        rs.getDouble("actual_litres"),
                        rs.getBoolean("completed")
                );
                list.add(alloc);
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load allocations from MySQL", e);
        }
    }
}
