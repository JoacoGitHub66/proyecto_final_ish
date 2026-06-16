package com.iot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.iot.models.dto.EventRequestDto;
import com.iot.models.dto.EventResponseDto;
import com.iot.models.entities.EventEntity;
import com.iot.models.entities.MateSessionEntity;
import com.iot.models.enums.EventType;
import com.iot.models.enums.SessionType; // AGREGADO
import com.iot.repositories.EventRepository;
import com.iot.repositories.MateSessionRepository;
import com.iot.services.EventService;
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
class EventServiceTest {

  @Mock private EventRepository eventRepository;
  @Mock private MateSessionRepository mateSessionRepository;

  @InjectMocks private EventService eventService;

  private EventEntity entity;
  private EventRequestDto request;

  // ── fixtures ──────────────────────────────────────────────────────────

  @BeforeEach
  void setUp() {
    entity =
        EventEntity.builder()
            .id(1L)
            .type(EventType.HEATING_STARTED)
            .timestamp(Instant.now())
            .build();

    request = EventRequestDto.builder().type(EventType.HEATING_STARTED).build();
  }

  // ── create() ──────────────────────────────────────────────────────────

  // Verifies that a new event is persisted and returned as a DTO.
  @Test
  void create_persistsEntityAndReturnsDto() {
    when(mateSessionRepository.findFirstBySessionType(
            SessionType.SYSTEM_STARTED)) // AGREGADO: mockeamos el método correcto
        .thenReturn(Optional.of(MateSessionEntity.builder().id(1L).build()));
    when(eventRepository.save(any(EventEntity.class))).thenReturn(entity);

    EventResponseDto result = eventService.create(request);

    assertThat(result).isNotNull();
    assertThat(result.getId()).isEqualTo(1L);
    assertThat(result.getType()).isEqualTo(EventType.HEATING_STARTED);
    verify(eventRepository, times(1)).save(any(EventEntity.class));
  }

  // ── findAll() ─────────────────────────────────────────────────────────

  // Verifies that all events are retrieved and mapped to DTOs.
  @Test
  void findAll_returnsAllEventsMappedToDtos() {
    EventEntity second =
        EventEntity.builder()
            .id(2L)
            .type(EventType.HEATING_STOPPED)
            .timestamp(Instant.now())
            .build();

    when(eventRepository.findAll(any(Sort.class))).thenReturn(List.of(entity, second));

    List<EventResponseDto> result = eventService.findAll();

    assertThat(result).hasSize(2);
    assertThat(result.get(0).getId()).isEqualTo(1L);
    assertThat(result.get(1).getId()).isEqualTo(2L);
  }

  // Verifies that an empty list is returned when no events exist.
  @Test
  void findAll_returnsEmptyListWhenNoEventsExist() {
    when(eventRepository.findAll(any(Sort.class))).thenReturn(List.of());

    List<EventResponseDto> result = eventService.findAll();

    assertThat(result).isEmpty();
  }

  // ── findLatest() ──────────────────────────────────────────────────────

  // Verifies that the most recent event is returned when one exists.
  @Test
  void findLatest_returnsDtoWhenEventExists() {
    when(eventRepository.findTopByOrderByTimestampDesc()).thenReturn(Optional.of(entity));

    EventResponseDto result = eventService.findLatest();

    assertThat(result).isNotNull();
    assertThat(result.getId()).isEqualTo(1L);
    assertThat(result.getType()).isEqualTo(EventType.HEATING_STARTED);
  }

  // Verifies that an exception is thrown when no events exist.
  @Test
  void findLatest_throwsWhenNoEventsExist() {
    when(eventRepository.findTopByOrderByTimestampDesc()).thenReturn(Optional.empty());

    assertThatThrownBy(() -> eventService.findLatest())
        .isInstanceOf(RuntimeException.class)
        .hasMessageContaining("No events found");
  }
}
