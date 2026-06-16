# DTOs — `com.iot.models.dto`

Objetos de transferencia de datos. Los **Request** definen lo que el ESP32 (o el frontend) manda en el body. Los **Response** definen lo que la API devuelve. Nunca se exponen entidades JPA directamente.

---

## Telemetría

### `TelemetryRequestDto` — entrada desde ESP32

| Campo | Tipo | Validaciones | Descripción |
|---|---|---|---|
| `temperature` | `Double` | `@NotNull` · `[0.0, 100.0]` | Temperatura actual del agua |
| `targetTemperature` | `Double` | `@NotNull` · `[10.0, 90.0]` | Temperatura objetivo (potenciómetro) |
| `waterLevel` | `Double` | `@NotNull` · `[0.0, 100.0]` | Nivel de agua en % |

### `TelemetryResponseDto` — salida al frontend

| Campo | Tipo | Descripción |
|---|---|---|
| `id` | `Long` | ID de la lectura |
| `temperature` | `Double` | Temperatura registrada |
| `targetTemperature` | `Double` | Temperatura objetivo |
| `waterLevel` | `Double` | Nivel de agua en % |
| `anomaly` | `AnomalyType` | Clasificación de anomalía (`NONE`, `DROP_WHILE_HEATING`, `OVERSHOOT`) |
| `sessionId` | `Long` | ID de la sesión a la que pertenece |
| `createdAt` | `Instant` | Timestamp de inserción |

---

## Sesiones

### `MateSessionRequestDto` — entrada desde ESP32

| Campo | Tipo | Validaciones | Descripción |
|---|---|---|---|
| `sessionType` | `SessionType` | `@NotNull` | `SYSTEM_STARTED` o `SYSTEM_STOPPED` |
| `totalPours` | `Integer` | — | Cantidad de cebadas de la sesión |

### `MateSessionResponseDto` — salida al frontend

| Campo | Tipo | Descripción |
|---|---|---|
| `id` | `Long` | ID de la sesión |
| `sessionType` | `SessionType` | Estado de la sesión |
| `totalPours` | `Integer` | Cantidad de cebadas |
| `averageTemperature` | `Double` | Temperatura promedio (calculada al cerrar) |
| `timestamp` | `Instant` | Timestamp de creación |

---

## Eventos

### `EventRequestDto` — entrada desde ESP32

| Campo | Tipo | Validaciones | Descripción |
|---|---|---|---|
| `type` | `EventType` | `@NotNull` | `HEATING_STARTED` o `HEATING_STOPPED` |

### `EventResponseDto` — salida al frontend

| Campo | Tipo | Descripción |
|---|---|---|
| `id` | `Long` | ID del evento |
| `type` | `EventType` | Tipo de evento |
| `timestamp` | `Instant` | Timestamp de inserción |

---

## Métricas

> Las métricas no tienen RequestDto — se calculan internamente al cerrar una sesión, nunca se crean por REST.

### `MetricResponseDto` — salida al frontend

| Campo | Tipo | Descripción |
|---|---|---|
| `id` | `Integer` | ID de la métrica |
| `type` | `MetricType` | Tipo (`AVERAGE_TEMPERATURE`, `MEDIAN_TEMPERATURE`, `ANOMALY_COUNT`) |
| `value` | `Double` | Resultado numérico del cálculo |
| `unit` | `String` | Unidad de medida (ej: `°C`, `count`) |
| `createdAt` | `Instant` | Timestamp de inserción |