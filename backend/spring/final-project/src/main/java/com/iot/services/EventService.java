package com.iot.services;

import com.iot.models.dto.EventRequestDto;
import com.iot.models.dto.EventResponseDto;
import com.iot.models.entities.EventEntity;
import com.iot.models.entities.MateSessionEntity;
import com.iot.models.enums.SessionType; // AGREGADO
import com.iot.repositories.EventRepository;
import com.iot.repositories.MateSessionRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {

  private final EventRepository eventRepository;
  private final MateSessionRepository mateSessionRepository;

  public EventService(
      EventRepository eventRepository, MateSessionRepository mateSessionRepository) {
    this.eventRepository = eventRepository;
    this.mateSessionRepository = mateSessionRepository;
  }

  // Persists a new event from the ESP32
  @Transactional
  public EventResponseDto create(EventRequestDto dto) {
    MateSessionEntity activeSession =
        mateSessionRepository
            .findFirstBySessionType(
                SessionType
                    .SYSTEM_STARTED) // AGREGADO: busca la sesión activa, no la más reciente por
            // fecha
            .orElseThrow(
                () -> new EntityNotFoundException("No active mate session found")); // AGREGADO

    EventEntity entity =
        EventEntity.builder().type(dto.getType()).sessionId(activeSession).build(); // AGREGADO

    EventEntity saved = eventRepository.save(entity);
    return EventResponseDto.fromEntity(saved);
  }

  // Returns all events ordered by most recent first.
  @Transactional(readOnly = true)
  public List<EventResponseDto> findAll() {
    return eventRepository.findAll(Sort.by(Sort.Direction.DESC, "timestamp")).stream()
        .map(EventResponseDto::fromEntity)
        .toList();
  }

  /** Returns the latest event. */
  @Transactional(readOnly = true)
  public EventResponseDto findLatest() {

    Optional<EventEntity> entityOptional = eventRepository.findTopByOrderByTimestampDesc();

    if (entityOptional.isPresent()) {
      EventEntity entity = entityOptional.get();
      return EventResponseDto.fromEntity(entity);
    }

    throw new RuntimeException("No events found");
  }
}
