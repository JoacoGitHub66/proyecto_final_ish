# Entities — `com.iot.models.entities`

Entidades JPA mapeadas a las tablas de PostgreSQL. Nunca se devuelven directamente desde los controllers — siempre se convierten a DTOs antes de responder.

---

## `MateSessionEntity` → tabla `sessions`

Representa una sesión de mate. Se crea cuando el ESP32 reporta `SYSTEM_STARTED` y se actualiza a `SYSTEM_STOPPED` al finalizarla.

| Campo | Columna | Tipo | Descripción |
|---|---|---|---|
| `id` | `id` | `BIGINT` (PK) | Generado automáticamente |
| `sessionType` | `session_type` | `VARCHAR(64)` | Estado de la sesión (`SYSTEM_STARTED` / `SYSTEM_STOPPED`) |
| `totalPours` | `total_pours` | `INTEGER` | Cantidad de cebadas detectadas durante la sesión |
| `timestamp` | `created_at` | `TIMESTAMPTZ` | Generado automáticamente al insertar |

---

## `TelemetryEntity` → tabla `telemetry`

Representa una lectura de sensores enviada por el ESP32. Cada fila pertenece a una sesión activa.

| Campo | Columna | Tipo | Descripción |
|---|---|---|---|
| `id` | `id` | `BIGINT` (PK) | Generado automáticamente |
| `sessionId` | `session_id` | `BIGINT` (FK) | Sesión a la que pertenece la lectura |
| `temperature` | `temperature` | `DOUBLE` | Temperatura actual del agua |
| `targetTemperature` | `target_temperature` | `DOUBLE` | Temperatura objetivo configurada |
| `waterLevel` | `water_level` | `DOUBLE` | Nivel de agua en porcentaje [0, 100] |
| `anomaly` | `anomaly` | `VARCHAR` | Clasificación de anomalía (default: `NONE`) |
| `createdAt` | `created_at` | `TIMESTAMPTZ` | Generado automáticamente al insertar |

El campo `anomaly` es asignado por `AnomalyDetectionService` antes de persistir la lectura. Una vez guardado, no se actualiza.

---

## `EventEntity` → tabla `events`

Representa un evento discreto reportado por el ESP32 (ej: el calentador se encendió o apagó).

| Campo | Columna | Tipo | Descripción |
|---|---|---|---|
| `id` | `id` | `BIGINT` (PK) | Generado automáticamente |
| `type` | `type` | `VARCHAR(64)` | Tipo de evento (`HEATING_STARTED` / `HEATING_STOPPED`) |
| `sessionId` | `session_id` | `BIGINT` (FK) | Sesión activa al momento del evento |
| `timestamp` | `created_at` | `TIMESTAMPTZ` | Generado automáticamente al insertar |

---

## `MetricEntity` → tabla `metrics`

Representa una métrica calculada por el backend al cerrar una sesión. No se crea vía REST.

| Campo | Columna | Tipo | Descripción |
|---|---|---|---|
| `id` | `id` | `INTEGER` (PK) | Generado automáticamente |
| `sessionId` | `session_id` | `BIGINT` (FK) | Sesión a la que pertenece la métrica |
| `type` | `type` | `VARCHAR(64)` | Tipo de métrica (`AVERAGE_TEMPERATURE`, `MEDIAN_TEMPERATURE`, `ANOMALY_COUNT`) |
| `value` | `value` | `DOUBLE` | Resultado numérico del cálculo |
| `unit` | `unit` | `VARCHAR(20)` | Unidad de medida (ej: `°C`, `count`) |
| `createdAt` | `created_at` | `TIMESTAMPTZ` | Generado automáticamente al insertar |