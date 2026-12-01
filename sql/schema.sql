CREATE DATABASE IF NOT EXISTS farm_irrigation;
USE farm_irrigation;

CREATE TABLE IF NOT EXISTS fields (
    field_id INT PRIMARY KEY,
    field_name VARCHAR(100) NOT NULL,
    area_acres DOUBLE NOT NULL CHECK (area_acres > 0),
    water_requirement DOUBLE NOT NULL CHECK (water_requirement > 0),
    priority VARCHAR(10) NOT NULL CHECK (priority IN ('HIGH', 'MEDIUM', 'LOW')),
    flow_rate DOUBLE NOT NULL CHECK (flow_rate > 0)
);

CREATE TABLE IF NOT EXISTS time_slots (
    slot_id INT PRIMARY KEY,
    slot_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    booked BOOLEAN NOT NULL DEFAULT FALSE,
    CHECK (end_time > start_time),
    UNIQUE KEY uq_slot_date_start (slot_date, start_time)
);

CREATE TABLE IF NOT EXISTS daily_supply (
    supply_date DATE PRIMARY KEY,
    water_limit DOUBLE NOT NULL CHECK (water_limit > 0),
    used_litres DOUBLE NOT NULL DEFAULT 0 CHECK (used_litres >= 0)
);

CREATE TABLE IF NOT EXISTS irrigation_requests (
    request_id INT PRIMARY KEY,
    field_id INT NOT NULL,
    request_date DATE NOT NULL,
    requested_minutes INT NOT NULL CHECK (requested_minutes > 0),
    status VARCHAR(20) NOT NULL,
    FOREIGN KEY (field_id) REFERENCES fields(field_id)
);

CREATE TABLE IF NOT EXISTS allocations (
    allocation_id INT PRIMARY KEY,
    request_id INT NOT NULL UNIQUE,
    field_id INT NOT NULL,
    alloc_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    estimated_litres DOUBLE NOT NULL CHECK (estimated_litres >= 0),
    actual_minutes INT NOT NULL DEFAULT 0 CHECK (actual_minutes >= 0),
    actual_litres DOUBLE NOT NULL DEFAULT 0 CHECK (actual_litres >= 0),
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (request_id) REFERENCES irrigation_requests(request_id),
    FOREIGN KEY (field_id) REFERENCES fields(field_id)
);
