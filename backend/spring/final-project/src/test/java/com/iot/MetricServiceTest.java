package com.iot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.iot.models.dto.MetricResponseDto;
import com.iot.models.entities.MateSessionEntity;
import com.iot.models.entities.MetricEntity;
import com.iot.models.enums.MetricType;
import com.iot.models.enums.SessionType;
import com.iot.repositories.MateSessionRepository;
import com.iot.repositories.MetricRepository;
import com.iot.services.MetricService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class MetricServiceTest {

  @Mock private MetricRepository metricRepository;
  @Mock private MateSessionRepository mateSessionRepository;

  @InjectMocks private MetricService metricService;

  private MetricEntity entity;
  private MateSessionEntity session;

  // ── fixtures ──────────────────────────────────────────────────────────

  @BeforeEach
  void setUp() {
    session = MateSessionEntity.builder().id(1L).build();

    entity =
        MetricEntity.builder()
            .id(1)
            .sessionId(1L)
            .type(MetricType.AVERAGE_TEMPERATURE)
            .value(72.5)
            .unit("Celsius")
            .createdAt(Instant.now())
            .build();
  }

  // ── save() ────────────────────────────────────────────────────────────

  // Verifies that a metric is persisted and mapped to a DTO when an active session exists.
  @Test
  void save_persistsEntityAndReturnsDto() {
    when(mateSessionRepository.findFirstBySessionType(SessionType.SYSTEM_STARTED))
        .thenReturn(Optional.of(session));
    when(metricRepository.save(any(MetricEntity.class))).thenReturn(entity);

    MetricResponseDto result = metricService.save(MetricType.AVERAGE_TEMPERATURE, 72.5, "Celsius");

    assertThat(result).isNotNull();
    assertThat(result.getId()).isEqualTo(1);
    assertThat(result.getType()).isEqualTo(MetricType.AVERAGE_TEMPERATURE);
    assertThat(result.getValue()).isEqualTo(72.5);
    assertThat(result.getUnit()).isEqualTo("Celsius");
    verify(metricRepository, times(1)).save(any(MetricEntity.class));
  }

  // Verifies that an exception is thrown when no active session exists.
  @Test
  void save_throwsWhenNoActiveSession() {
    when(mateSessionRepository.findFirstBySessionType(SessionType.SYSTEM_STARTED))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> metricService.save(MetricType.AVERAGE_TEMPERATURE, 72.5, "Celsius"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("No active mate session found.");

    verify(metricRepository, never()).save(any());
  }

  // ── findAll() ─────────────────────────────────────────────────────────

  // Verifies that all metrics are retrieved and mapped to DTOs.
  @Test
  void findAll_returnsAllMetricsMappedToDtos() {
    MetricEntity second =
        MetricEntity.builder()
            .id(2)
            .sessionId(1L)
            .type(MetricType.MEDIAN_TEMPERATURE)
            .value(70.0)
            .unit("Celsius")
            .createdAt(Instant.now())
            .build();

    when(metricRepository.findAll(any(Sort.class))).thenReturn(List.of(entity, second));

    List<MetricResponseDto> result = metricService.findAll();

    assertThat(result).hasSize(2);
    assertThat(result.get(0).getId()).isEqualTo(1);
    assertThat(result.get(1).getId()).isEqualTo(2);
  }

  // Verifies that an empty list is returned when no metrics exist.
  @Test
  void findAll_returnsEmptyListWhenNoMetricsExist() {
    when(metricRepository.findAll(any(Sort.class))).thenReturn(List.of());

    List<MetricResponseDto> result = metricService.findAll();

    assertThat(result).isEmpty();
  }

  // ── findByType() ──────────────────────────────────────────────────────

  // Verifies that metrics filtered by type are returned correctly.
  @Test
  void findByType_returnsMetricsOfGivenType() {
    when(metricRepository.findByTypeOrderByCreatedAtDesc(MetricType.AVERAGE_TEMPERATURE))
        .thenReturn(List.of(entity));

    List<MetricResponseDto> result = metricService.findByType(MetricType.AVERAGE_TEMPERATURE);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).getType()).isEqualTo(MetricType.AVERAGE_TEMPERATURE);
  }

  // Verifies that an empty list is returned when no metrics of that type exist.
  @Test
  void findByType_returnsEmptyListWhenNoMetricsOfType() {
    when(metricRepository.findByTypeOrderByCreatedAtDesc(MetricType.MEDIAN_TEMPERATURE))
        .thenReturn(List.of());

    List<MetricResponseDto> result = metricService.findByType(MetricType.MEDIAN_TEMPERATURE);

    assertThat(result).isEmpty();
  }

  // ── findLatestByType() ────────────────────────────────────────────────

  // Verifies that the most recent metric of a given type is returned when it exists.
  @Test
  void findLatestByType_returnsDtoWhenMetricExists() {
    when(metricRepository.findTopByTypeOrderByCreatedAtDesc(MetricType.AVERAGE_TEMPERATURE))
        .thenReturn(Optional.of(entity));

    Optional<MetricResponseDto> result =
        metricService.findLatestByType(MetricType.AVERAGE_TEMPERATURE);

    assertThat(result).isPresent();
    assertThat(result.get().getId()).isEqualTo(1);
    assertThat(result.get().getType()).isEqualTo(MetricType.AVERAGE_TEMPERATURE);
  }

  // Verifies that an empty Optional is returned when no metric of that type exists.
  @Test
  void findLatestByType_returnsEmptyOptionalWhenNoMetricExists() {
    when(metricRepository.findTopByTypeOrderByCreatedAtDesc(MetricType.MEDIAN_TEMPERATURE))
        .thenReturn(Optional.empty());

    Optional<MetricResponseDto> result =
        metricService.findLatestByType(MetricType.MEDIAN_TEMPERATURE);

    assertThat(result).isEmpty();
  }
}
