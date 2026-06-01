package com.example.purplle.repository;

import com.example.purplle.entity.ZoneTelemetry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelemetryRepository extends JpaRepository<ZoneTelemetry, Long> {
}