package com.iot.repositories;

import com.iot.models.entities.TelemetryEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TelemetryRepository extends JpaRepository<TelemetryEntity, Long> {

  // Returns the most recent telemetry reading across all sessions.
  Optional<TelemetryEntity> findTopByOrderByCreatedAtDesc();

  // Returns the most recent reading for a specific session.
  // Used by AnomalyDetectionService to compare the incoming reading against the previous one.
  Optional<TelemetryEntity> findTopBySessionIdIdOrderByCreatedAtDesc(Long sessionId);

  // Returns all telemetry readings for a given session.
  // Used by AverageTemperatureListener and MedianTemperatureListener at session close.
  @Query("SELECT t FROM TelemetryEntity t WHERE t.sessionId.id = :sessionId")
  List<TelemetryEntity> findBySessionId(@Param("sessionId") Long sessionId);
}
