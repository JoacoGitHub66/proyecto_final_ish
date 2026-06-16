package com.iot.services;

import com.iot.models.entities.TelemetryEntity;
import com.iot.models.enums.AnomalyType;
import com.iot.repositories.TelemetryRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AnomalyDetectionService {

  // Tolerance in °C above the target — readings within this margin are not flagged as OVERSHOOT
  static final double OVERSHOOT_THRESHOLD_CELSIUS = 2.0;

  private final TelemetryRepository telemetryRepository;

  // Fetches the previous reading from the DB and delegates comparison to classifyPair()
  public AnomalyType classify(Long sessionId, double newTemp, double targetTemp) {

    // Looks up the last saved reading for this session
    Optional<TelemetryEntity> previousOpt =
        telemetryRepository.findTopBySessionIdIdOrderByCreatedAtDesc(sessionId);

    // First reading of the session — nothing to compare against
    if (previousOpt.isEmpty()) {
      return AnomalyType.NONE;
    }

    // Previous reading exists — compare the two temperatures
    double prevTemp = previousOpt.get().getTemperature();
    return classifyPair(prevTemp, newTemp, targetTemp);
  }

  // Pure comparison logic — no DB access, receives two consecutive readings directly
  public AnomalyType classifyPair(double prevTemp, double currTemp, double targetTemp) {

    // Condition 1 — DROP_WHILE_HEATING
    // target not yet reached AND temperature dropped → unexpected heat loss
    boolean stillHeating = prevTemp < targetTemp;
    boolean dropped = currTemp < prevTemp;
    if (stillHeating && dropped) {
      return AnomalyType.DROP_WHILE_HEATING;
    }

    // Condition 2 — OVERSHOOT
    // target already reached AND temperature exceeded target by more than 2°
    boolean targetReached = prevTemp >= targetTemp;
    boolean overshoot = currTemp > targetTemp + OVERSHOOT_THRESHOLD_CELSIUS;
    if (targetReached && overshoot) {
      return AnomalyType.OVERSHOOT_WATER;
    }

    // Neither condition met — normal reading
    return AnomalyType.NONE;
  }
}
