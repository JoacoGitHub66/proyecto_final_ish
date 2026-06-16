package com.iot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.iot.models.entities.TelemetryEntity;
import com.iot.models.enums.AnomalyType;
import com.iot.repositories.TelemetryRepository;
import com.iot.services.AnomalyDetectionService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AnomalyDetectionServiceTest {

  @Mock private TelemetryRepository telemetryRepository;

  @InjectMocks private AnomalyDetectionService anomalyDetectionService;

  private static final Long SESSION_ID = 1L;

  // ── fixtures ──────────────────────────────────────────────────────────

  @BeforeEach
  void setUp() {}

  // ── classify() ────────────────────────────────────────────────────────

  // Verifies that NONE is returned when no previous reading exists (first reading of a session).
  @Test
  void classify_returnsNoneWhenNoPreviousReadingExists() {
    when(telemetryRepository.findTopBySessionIdIdOrderByCreatedAtDesc(SESSION_ID))
        .thenReturn(Optional.empty());

    AnomalyType result = anomalyDetectionService.classify(SESSION_ID, 65.0, 80.0);

    assertThat(result).isEqualTo(AnomalyType.NONE);
  }

  // Verifies that DROP_WHILE_HEATING is returned when temperature drops during active heating.
  @Test
  void classify_returnsDropWhileHeatingWhenTemperatureDropsBelowTarget() {
    TelemetryEntity previous = TelemetryEntity.builder().temperature(62.0).build();
    when(telemetryRepository.findTopBySessionIdIdOrderByCreatedAtDesc(SESSION_ID))
        .thenReturn(Optional.of(previous));

    AnomalyType result = anomalyDetectionService.classify(SESSION_ID, 60.0, 80.0);

    assertThat(result).isEqualTo(AnomalyType.DROP_WHILE_HEATING);
  }

  // Verifies that OVERSHOOT is returned when temperature exceeds target by more than threshold.
  @Test
  void classify_returnsOvershootWhenTemperatureExceedsTargetPlusThreshold() {
    TelemetryEntity previous = TelemetryEntity.builder().temperature(80.0).build();
    when(telemetryRepository.findTopBySessionIdIdOrderByCreatedAtDesc(SESSION_ID))
        .thenReturn(Optional.of(previous));

    AnomalyType result = anomalyDetectionService.classify(SESSION_ID, 83.0, 80.0);

    assertThat(result).isEqualTo(AnomalyType.OVERSHOOT_WATER);
  }

  // Verifies that NONE is returned for a normal temperature increase during heating.
  @Test
  void classify_returnsNoneForNormalTemperatureRiseDuringHeating() {
    TelemetryEntity previous = TelemetryEntity.builder().temperature(65.0).build();
    when(telemetryRepository.findTopBySessionIdIdOrderByCreatedAtDesc(SESSION_ID))
        .thenReturn(Optional.of(previous));

    AnomalyType result = anomalyDetectionService.classify(SESSION_ID, 68.0, 80.0);

    assertThat(result).isEqualTo(AnomalyType.NONE);
  }

  // ── classifyPair() ────────────────────────────────────────────────────

  // Verifies that DROP_WHILE_HEATING is returned when temp drops and target is not yet reached.
  @Test
  void classifyPair_returnsDropWhileHeatingWhenDropOccursDuringHeating() {
    AnomalyType result = anomalyDetectionService.classifyPair(61.0, 59.0, 70.0);

    assertThat(result).isEqualTo(AnomalyType.DROP_WHILE_HEATING);
  }

  // Verifies that OVERSHOOT is returned when prev >= target and current > target + threshold.
  @Test
  void classifyPair_returnsOvershootWhenCurrentExceedsTargetPlusThreshold() {
    AnomalyType result = anomalyDetectionService.classifyPair(70.0, 73.0, 70.0);

    assertThat(result).isEqualTo(AnomalyType.OVERSHOOT_WATER);
  }

  // Verifies that NONE is returned when temperature is rising normally below target.
  @Test
  void classifyPair_returnsNoneWhenTemperatureRisesNormallyBelowTarget() {
    AnomalyType result = anomalyDetectionService.classifyPair(60.0, 63.0, 80.0);

    assertThat(result).isEqualTo(AnomalyType.NONE);
  }

  // Verifies that NONE is returned when temperature exceeds target but within threshold tolerance.
  @Test
  void classifyPair_returnsNoneWhenOvershootIsWithinThreshold() {
    // target=70, current=71.5 → overshoot of 1.5, below the 2.0 threshold
    AnomalyType result = anomalyDetectionService.classifyPair(70.0, 71.5, 70.0);

    assertThat(result).isEqualTo(AnomalyType.NONE);
  }

  // Verifies that NONE is returned when temperature drops but target has already been reached.
  @Test
  void classifyPair_returnsNoneWhenDropOccursAfterTargetReached() {
    // prev >= target (70 >= 70), current drops but does not overshoot → NONE
    AnomalyType result = anomalyDetectionService.classifyPair(70.0, 69.0, 70.0);

    assertThat(result).isEqualTo(AnomalyType.NONE);
  }

  // Verifies that the OVERSHOOT threshold boundary is respected (exactly at threshold → NONE).
  @Test
  void classifyPair_returnsNoneWhenOvershootEqualsThresholdExactly() {
    // target=70, current=72 → overshoot of 2.0, NOT greater than threshold → NONE
    AnomalyType result = anomalyDetectionService.classifyPair(70.0, 72.0, 70.0);

    assertThat(result).isEqualTo(AnomalyType.NONE);
  }

  // Verifies that OVERSHOOT is triggered just above the threshold boundary.
  @Test
  void classifyPair_returnsOvershootJustAboveThreshold() {
    // target=70, current=72.01 → overshoot of 2.01, just above the 2.0 threshold → OVERSHOOT
    AnomalyType result = anomalyDetectionService.classifyPair(70.0, 72.01, 70.0);

    assertThat(result).isEqualTo(AnomalyType.OVERSHOOT_WATER);
  }
}
