# Repositories — `com.iot.repositories`

Interfaces JPA que extienden `JpaRepository`. Spring genera la implementación automáticamente a partir del nombre de los métodos o de las queries anotadas con `@Query`.

---

## `EventRepository`

Entidad: `EventEntity` · PK: `Long`

| Método | Descripción |
|---|---|
| `findTopByOrderByTimestampDesc()` | Devuelve el evento más reciente |

---

## `MateSessionRepository`

Entidad: `MateSessionEntity` · PK: `Long`

| Método | Descripción |
|---|---|
| `findFirstByOrderByTimestampDesc()` | Devuelve la sesión más reciente |
| `findFirstBySessionType(SessionType)` | Busca la primera sesión con un estado dado — usado para encontrar la sesión activa (`SYSTEM_STARTED`) |

---

## `MetricRepository`

Entidad: `MetricEntity` · PK: `Integer`

| Método | Descripción |
|---|---|
| `findBySessionId(Long)` | Devuelve todas las métricas de una sesión |
| `findByTypeOrderByCreatedAtDesc(MetricType)` | Devuelve todas las métricas de un tipo, de más nueva a más vieja |
| `findTopByTypeOrderByCreatedAtDesc(MetricType)` | Devuelve la métrica más reciente de un tipo |

---

## `TelemetryRepository`

Entidad: `TelemetryEntity` · PK: `Long`

| Método | Descripción |
|---|---|
| `findTopByOrderByCreatedAtDesc()` | Devuelve la lectura más reciente de todas las sesiones |
| `findTopBySessionIdIdOrderByCreatedAtDesc(Long)` | Devuelve la lectura más reciente de una sesión específica — usado por `AnomalyDetectionService` para comparar contra la lectura anterior |
| `findBySessionId(Long)` | Devuelve todas las lecturas de una sesión — usado por `AverageTemperatureListener` y `MedianTemperatureListener` al cerrar sesión (`@Query` JPQL) |