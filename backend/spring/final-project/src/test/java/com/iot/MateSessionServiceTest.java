package com.iot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.iot.models.dto.MateSessionRequestDto;
import com.iot.models.dto.MateSessionResponseDto;
import com.iot.models.entities.MateSessionEntity;
import com.iot.models.enums.SessionType;
import com.iot.observer.SessionClosedEvent;
import com.iot.observer.SessionObserver;
import com.iot.repositories.MateSessionRepository;
import com.iot.services.MateSessionService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MateSessionServiceTest {

  @Mock private MateSessionRepository mateSessionRepository;
  @Mock private SessionObserver observer;

  private MateSessionService mateSessionService;

  private MateSessionEntity startedSession;
  private MateSessionRequestDto request;

  // ── fixtures ──────────────────────────────────────────────────────────

  @BeforeEach
  void setUp() {
    mateSessionService = new MateSessionService(mateSessionRepository, List.of(observer));

    startedSession =
        MateSessionEntity.builder()
            .id(1L)
            .sessionType(SessionType.SYSTEM_STARTED)
            .totalPours(0)
            .timestamp(Instant.now())
            .build();

    request =
        MateSessionRequestDto.builder()
            .sessionType(SessionType.SYSTEM_STARTED)
            .totalPours(0)
            .build();
  }

  // ── create() ──────────────────────────────────────────────────────────

  // Verifies that a new session is created and returned as a DTO when no active session exists.
  @Test
  void create_persistsEntityAndReturnsDtoWhenNoActiveSession() {
    when(mateSessionRepository.findFirstBySessionType(SessionType.SYSTEM_STARTED))
        .thenReturn(Optional.empty());
    when(mateSessionRepository.save(any(MateSessionEntity.class))).thenReturn(startedSession);

    MateSessionResponseDto result = mateSessionService.create(request);

    assertThat(result).isNotNull();
    assertThat(result.getId()).isEqualTo(1L);
    assertThat(result.getSessionType()).isEqualTo(SessionType.SYSTEM_STARTED);
    verify(mateSessionRepository, times(1)).save(any(MateSessionEntity.class));
  }

  // Verifies that an exception is thrown when an active session already exists.
  @Test
  void create_throwsWhenActiveSessionAlreadyExists() {
    when(mateSessionRepository.findFirstBySessionType(SessionType.SYSTEM_STARTED))
        .thenReturn(Optional.of(startedSession));

    assertThatThrownBy(() -> mateSessionService.create(request))
        .isInstanceOf(RuntimeException.class)
        .hasMessageContaining("Session already exists");

    verify(mateSessionRepository, never()).save(any());
  }

  // ── finishSession() ───────────────────────────────────────────────────

  // Verifies that an active session is stopped, updated, and all observers are notified.
  @Test
  void finishSession_stopsActiveSessionAndNotifiesObservers() {
    MateSessionRequestDto finishRequest =
        MateSessionRequestDto.builder()
            .sessionType(SessionType.SYSTEM_STOPPED)
            .totalPours(5)
            .build();

    MateSessionEntity savedStopped =
        MateSessionEntity.builder()
            .id(1L)
            .sessionType(SessionType.SYSTEM_STOPPED)
            .totalPours(5)
            .timestamp(Instant.now())
            .build();

    when(mateSessionRepository.findFirstBySessionType(SessionType.SYSTEM_STARTED))
        .thenReturn(Optional.of(startedSession));
    when(mateSessionRepository.save(any(MateSessionEntity.class))).thenReturn(savedStopped);

    mateSessionService.finishSession(finishRequest);

    verify(mateSessionRepository, times(1)).save(any(MateSessionEntity.class));
    ArgumentCaptor<SessionClosedEvent> eventCaptor =
        ArgumentCaptor.forClass(SessionClosedEvent.class);
    verify(observer, times(1)).onSessionClosed(eventCaptor.capture());
    assertThat(eventCaptor.getValue().getSessionId()).isEqualTo(1L);
  }

  // Verifies that an exception is thrown when there is no active session to finish.
  @Test
  void finishSession_throwsWhenNoActiveSession() {
    MateSessionRequestDto finishRequest =
        MateSessionRequestDto.builder()
            .sessionType(SessionType.SYSTEM_STOPPED)
            .totalPours(3)
            .build();

    when(mateSessionRepository.findFirstBySessionType(SessionType.SYSTEM_STARTED))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> mateSessionService.finishSession(finishRequest))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("No active mate session found");

    verify(mateSessionRepository, never()).save(any());
    verify(observer, never()).onSessionClosed(any());
  }

  // ── subscribe() / unsubscribe() ───────────────────────────────────────

  // Verifies that a newly subscribed observer receives notifications.
  @Test
  void subscribe_addedObserverReceivesNotification() {
    MateSessionService freshService = new MateSessionService(mateSessionRepository, List.of());

    SessionObserver newObserver = mock(SessionObserver.class);
    freshService.subscribe(newObserver);

    SessionClosedEvent event = new SessionClosedEvent(42L);
    freshService.notifyObservers(event);

    verify(newObserver, times(1)).onSessionClosed(event);
  }

  // Verifies that an unsubscribed observer no longer receives notifications.
  @Test
  void unsubscribe_removedObserverDoesNotReceiveNotification() {
    mateSessionService.unsubscribe(observer);

    SessionClosedEvent event = new SessionClosedEvent(99L);
    mateSessionService.notifyObservers(event);

    verify(observer, never()).onSessionClosed(any());
  }

  // ── notifyObservers() ─────────────────────────────────────────────────

  // Verifies that all registered observers are notified on a given event.
  @Test
  void notifyObservers_notifiesAllRegisteredObservers() {
    SessionObserver secondObserver = mock(SessionObserver.class);
    mateSessionService.subscribe(secondObserver);

    SessionClosedEvent event = new SessionClosedEvent(7L);
    mateSessionService.notifyObservers(event);

    verify(observer, times(1)).onSessionClosed(event);
    verify(secondObserver, times(1)).onSessionClosed(event);
  }
}
