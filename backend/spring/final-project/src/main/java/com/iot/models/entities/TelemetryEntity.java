package com.iot.models.entities;

import com.iot.models.enums.AnomalyType;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
// ELIMINADO: import lombok.Getter — redundante, @Data ya incluye getters
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

/**
 * JPA entity mapped to the {@code telemetry} table.
 *
 * <p>Each row represents one sensor reading sent by the ESP32. The {@code anomaly} column is set by
 * {@link com.iot.services.AnomalyDetectionService} before the entity is saved, classifying whether
 * this reading is anomalous and why. Defaults to {@link AnomalyType#NONE}.
 *
 * <p>Never return this type from REST controllers — use {@link
 * com.iot.models.dto.TelemetryResponseDto}.
 */
@Entity
@Table(name = "telemetry")
@Data
@Builder
// ELIMINADO: @Getter — redundante, @Data ya lo incluye
@NoArgsConstructor
@AllArgsConstructor
public class TelemetryEntity {

  // Unique identifier generated automatically by the database
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "session_id", nullable = false)
  // Active session this reading belongs to
  private MateSessionEntity sessionId;

  // Current water temperature measured by the sensor
  @Column(name = "temperature", nullable = false)
  private Double temperature;

  // Target temperature configured for the system
  @Column(name = "target_temperature", nullable = false)
  private Double targetTemperature;

  // Current water level percentage detected by the sensor — range [0, 100]
  @Column(name = "water_level", nullable = false)
  private Double waterLevel;

  // Anomaly classification for this reading. Set before insert; never updated afterwards.
  // NONE means the reading is within expected parameters.
  @Enumerated(EnumType.STRING)
  @Column(name = "anomaly", nullable = false)
  @Builder.Default
  private AnomalyType anomaly = AnomalyType.NONE;

  // Timestamp automatically generated when the reading is stored
  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;
}
