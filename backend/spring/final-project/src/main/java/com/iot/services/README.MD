# Services — `com.iot.services`

Capa de lógica de negocio. Los controllers y listeners solo hablan con esta capa; nunca acceden a repositorios directamente.

---

## `MateSessionService`

Gestiona el ciclo de vida de las sesiones y actúa como **Subject** del patrón Observer.

| Método | Descripción |
|---|---|
| `create(MateSessionRequestDto)` | Crea una sesión nueva con `SYSTEM_STARTED`. Lanza `IllegalStateException` si ya hay una activa |
| `finishSession(MateSessionRequestDto)` | Marca la sesión como `SYSTEM_STOPPED` y notifica a todos los observers |
| `findAll()` | Devuelve todas las sesiones ordenadas de más nueva a más vieja |
| `findLatest()` | Devuelve la sesión más reciente |
| `subscribe(SessionObserver)` | Registra un observer |
| `unsubscribe(SessionObserver)` | Elimina un observer |
| `notifyObservers(SessionClosedEvent)` | Itera y notifica a todos los observers registrados |

---

## `TelemetryService`

Ingesta lecturas del ESP32 y las persiste con su clasificación de anomalía.

| Método | Descripción |
|---|---|
| `create(TelemetryRequestDto)` | Clasifica la lectura con `AnomalyDetectionService` **antes** de guardarla y la persiste asociada a la sesión activa |
| `findAll()` | Devuelve todas las lecturas ordenadas de más nueva a más vieja |
| `findLatest()` | Devuelve la lectura más reciente |

---

## `EventService`

Ingesta eventos discretos del ESP32 y los asocia a la sesión más reciente.

| Método | Descripción |
|---|---|
| `create(EventRequestDto)` | Persiste el evento vinculado a la última sesión. Lanza `EntityNotFoundException` si no hay sesión |
| `findAll()` | Devuelve todos los eventos ordenados de más nuevo a más viejo |
| `findLatest()` | Devuelve el evento más reciente. Lanza `RuntimeException` si no hay ninguno |

---

## `MetricService`

Consulta y persiste métricas calculadas por los listeners. No está expuesto a clientes externos.

| Método | Descripción |
|---|---|
| `save(MetricType, Double, String)` | Persiste una métrica asociada a la sesión activa. Lanza `IllegalStateException` si no hay sesión activa |
| `findAll()` | Devuelve todas las métricas ordenadas de más nueva a más vieja |
| `findByType(MetricType)` | Devuelve todas las métricas de un tipo dado |
| `findLatestByType(MetricType)` | Devuelve la métrica más reciente de un tipo dado |

---

## `AnomalyDetectionService`

Algoritmo de detección de anomalías en tiempo real. Es llamado por `TelemetryService` en cada lectura entrante, **antes** de persistirla.

Compara la lectura nueva contra la anterior de la misma sesión y clasifica dos condiciones:

| Anomalía | Condición |
|---|---|
| `DROP_WHILE_HEATING` | La temperatura bajó mientras todavía no se alcanzaba el objetivo |
| `OVERSHOOT` | La temperatura superó el objetivo en más de **2 °C** (`OVERSHOOT_THRESHOLD_CELSIUS`) |
| `NONE` | No hay lectura previa o ninguna condición se cumplió |

| Método | Descripción |
|---|---|
| `classify(Long sessionId, double newTemp, double targetTemp)` | Punto de entrada público — consulta la lectura previa en el repositorio y delega en `classifyPair` |
| `classifyPair(double prevTemp, double currTemp, double targetTemp)` | Lógica pura de clasificación, sin acceso a repositorio — testeable de forma unitaria |