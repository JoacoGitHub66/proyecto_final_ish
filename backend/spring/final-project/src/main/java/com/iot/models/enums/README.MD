# Enums — `com.iot.models.enums`

Constantes compartidas por entidades, DTOs y servicios. Ningún enum tiene lógica; son puramente descriptivos.

---

## `AnomalyType`

Clasifica el tipo de anomalía detectada.

| Valor | Descripción |
|---|---|
| `NONE` | Sin anomalía detectada |
| `DROP_WHILE_HEATING` | Caída de temperatura mientras el sistema estaba calentando |
| `OVERSHOOT` | Temperatura superó el objetivo configurado |

---

## `EventType`

Representa eventos discretos reportados por el ESP32.

| Valor | Descripción |
|---|---|
| `HEATING_STARTED` | El sistema comenzó a calentar |
| `HEATING_STOPPED` | El sistema dejó de calentar |

---

## `MetricType`

Identifica el tipo de métrica computada al cerrar una sesión.

| Valor | Descripción |
|---|---|
| `AVERAGE_TEMPERATURE` | Temperatura promedio de la sesión |
| `MEDIAN_TEMPERATURE` | Temperatura mediana de la sesión |

---

## `SessionType`

Representa el estado del ciclo de vida de una sesión de mate.

| Valor | Descripción |
|---|---|
| `SYSTEM_STARTED` | Sesión iniciada (sistema activo) |
| `SYSTEM_STOPPED` | Sesión finalizada |