package com.iot.services;

import com.iot.models.dto.MateSessionRequestDto;
import com.iot.models.dto.MateSessionResponseDto;
import com.iot.models.entities.MateSessionEntity;
import com.iot.models.enums.SessionType;
import com.iot.observer.SessionClosedEvent;
import com.iot.observer.SessionObserver;
import com.iot.repositories.MateSessionRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.NonNull;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MateSessionService {

  private final MateSessionRepository mateSessionRepository;
  private final List<SessionObserver> observers = new ArrayList<>();

  public MateSessionService(MateSessionRepository repository, List<SessionObserver> observers) {
    this.mateSessionRepository = repository;
    this.observers.addAll(observers);
  }

  // ── SessionSubject ──────────────────────────────────────────

  // Registers a new observer.
  public void subscribe(SessionObserver observer) {
    observers.add(observer);
  }

  // Removes an existing observer.
  public void unsubscribe(SessionObserver observer) {
    observers.remove(observer);
  }

  // Notifies all registered observers when an event occurs.
  public void notifyObservers(SessionClosedEvent event) {
    for (SessionObserver observer : observers) {
      observer.onSessionClosed(event);
    }
  }

  // ── lógica de negocio ───────────────────────────────────────
  @Transactional
  public MateSessionResponseDto create(MateSessionRequestDto request) {
     Optional<MateSessionEntity> lastSessionOpt = mateSessionRepository.findFirstByOrderByTimestampDesc();
     
    if (lastSessionOpt.isPresent() && lastSessionOpt.get().getSessionType() == SessionType.SYSTEM_STARTED) {
      throw new IllegalStateException("Session already exists and is active");
    }


    MateSessionEntity entity =
            MateSessionEntity.builder()
                    .sessionType(SessionType.SYSTEM_STARTED)
                    .totalPours(request.getTotalPours())
                    .build();

    MateSessionEntity saved = mateSessionRepository.save(entity);
    return MateSessionResponseDto.fromEntity(saved);
  }

  @Transactional
  public void finishSession(@NonNull MateSessionRequestDto dto) {
    Optional<MateSessionEntity> lastSessionOpt = mateSessionRepository.findFirstByOrderByTimestampDesc();


    if (lastSessionOpt.isEmpty() || lastSessionOpt.get().getSessionType() == SessionType.SYSTEM_STOPPED) {
      throw new IllegalStateException("No active mate session found");
    }

    MateSessionEntity entity =
        MateSessionEntity.builder()
            .sessionType(SessionType.SYSTEM_STOPPED)
            .totalPours(dto.getTotalPours())
            .build();

    MateSessionEntity saved = mateSessionRepository.save(entity); 
    notifyObservers(new SessionClosedEvent(saved.getId()));


  }

  @Transactional(readOnly = true)
  public List<MateSessionResponseDto> findAll() {
    return mateSessionRepository.findAll(Sort.by(Sort.Direction.DESC, "timestamp")).stream()
        .map(MateSessionResponseDto::fromEntity)
        .toList();
  }

  /** Returns the most recent session, or empty if none exist. */
  @Transactional(readOnly = true)
  public Optional<MateSessionResponseDto> findLatest() {
    return mateSessionRepository
        .findFirstBySessionType(
            SessionType
                .SYSTEM_STARTED) // AGREGADO: busca la sesión activa, no la más reciente por fecha
        .map(MateSessionResponseDto::fromEntity);
  }
}
