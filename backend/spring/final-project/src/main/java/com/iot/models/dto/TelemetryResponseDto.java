package com.iot.models.dto;

import com.iot.models.entities.TelemetryEntity;
import com.iot.models.enums.AnomalyType;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TelemetryResponseDto {

  private Long id;
  private Double temperature;
  private Double targetTemperature;
  private Double waterLevel;
  private AnomalyType anomaly;
  private Instant createdAt;
  private Long sessionId;

  public static TelemetryResponseDto fromEntity(TelemetryEntity entity) {
    return TelemetryResponseDto.builder()
        .id(entity.getId())
        .temperature(entity.getTemperature())
        .targetTemperature(entity.getTargetTemperature())
        .waterLevel(entity.getWaterLevel())
        .anomaly(entity.getAnomaly())
        .createdAt(entity.getCreatedAt())
        .sessionId(entity.getSessionId().getId())
        .build();
  }
}
