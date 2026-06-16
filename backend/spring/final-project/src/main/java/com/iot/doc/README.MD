# API Reference — IoT Mate Backend

Base URL: `http://localhost:8080`

Todos los endpoints devuelven JSON. Los errores de validación siguen el formato estándar detallado al final.

---

## Formato de respuestas

**Éxito con un objeto:**
```json
{
  "id": 1,
  "type": "HEATING_STARTED",
  "timestamp": "2024-06-15T14:30:00Z"
}
```

**Éxito con lista:**
```json
[
  { "id": 1, ... },
  { "id": 2, ... }
]
```

**Error de validación (400):**
```json
{
  "code": "VALIDATION_ERROR",
  "message": "The request data is invalid",
  "details": [
    { "field": "temperature", "message": "must not be null" }
  ]
}
```

---

## Telemetría `/telemetry`

Lecturas del sensor enviadas por el ESP32 (temperatura actual, temperatura objetivo, nivel de agua).

### `POST /telemetry`
Guarda una nueva lectura del sensor. Lo llama el ESP32.

**Body:**
```json
{
  "temperature": 75.5,        // °C actual del sensor — entre 0.0 y 100.0, requerido
  "targetTemperature": 80.0,  // °C objetivo del potenciómetro — entre 10.0 y 90.0, requerido
  "waterLevel": 65.0          // % de nivel de agua — entre 0.0 y 100.0, requerido
}
```

**Respuesta `201 Created`:**
```json
{
  "id": 42,
  "temperature": 75.5,
  "targetTemperature": 80.0,
  "waterLevel": 65.0,
  "anomaly": "NONE",          // NONE | DROP_WHILE_HEATING | OVERSHOOT
  "createdAt": "2024-06-15T14:30:00Z",
  "sessionId": 7
}
```

---

### `GET /telemetry`
Devuelve todo el historial de telemetría, del más reciente al más antiguo. Lo consume el frontend.

**Respuesta `200 OK`:**
```json
[
  {
    "id": 42,
    "temperature": 75.5,
    "targetTemperature": 80.0,
    "waterLevel": 65.0,
    "anomaly": "NONE",
    "createdAt": "2024-06-15T14:30:00Z",
    "sessionId": 7
  },
  ...
]
```

---

### `GET /telemetry/latest`
Devuelve la lectura más reciente del sensor.

**Respuesta `200 OK`:** igual al objeto de arriba.
**Respuesta `404 Not Found`:** si no hay lecturas aún.

---

## Eventos `/events`

Eventos discretos del sistema (inicio/fin de calentamiento).

### `POST /events`
Registra un nuevo evento enviado por el ESP32.

**Body:**
```json
{
  "type": "HEATING_STARTED"  // HEATING_STARTED | HEATING_STOPPED — requerido
}
```

**Respuesta `201 Created`:**
```json
{
  "id": 10,
  "type": "HEATING_STARTED",
  "timestamp": "2024-06-15T14:31:00Z",
  "deviceId": null
}
```

---

### `GET /events`
Devuelve todos los eventos, del más reciente al más antiguo.

**Respuesta `200 OK`:**
```json
[
  {
    "id": 10,
    "type": "HEATING_STARTED",
    "timestamp": "2024-06-15T14:31:00Z",
    "deviceId": null
  },
  ...
]
```

---

### `GET /events/latest`
Devuelve el evento más reciente.

**Respuesta `200 OK`:** igual al objeto de arriba.

---

## Sesiones `/sessions`

Una sesión representa el ciclo de vida del sistema (encendido → apagado).

### `POST /sessions`
Registra el inicio de una sesión. El ESP32 lo llama cuando arranca.

**Body:**
```json
{
  "sessionType": "SYSTEM_STARTED",  // SYSTEM_STARTED | SYSTEM_STOPPED — requerido
  "totalPours": null                 // cantidad de cebadas (opcional al inicio)
}
```

**Respuesta `201 Created`:**
```json
{
  "id": 7,
  "sessionType": "SYSTEM_STARTED",
  "totalPours": null,
  "averageTemperature": null,
  "timestamp": "2024-06-15T14:00:00Z"
}
```

---

### `POST /sessions/finish`
Cierra la sesión activa. El ESP32 lo llama al apagarse, enviando el resumen.

**Body:**
```json
{
  "sessionType": "SYSTEM_STOPPED",  // requerido
  "totalPours": 5                    // cantidad total de cebadas durante la sesión
}
```

**Respuesta `200 OK`:** sin body.

---

### `GET /sessions`
Devuelve todas las sesiones registradas.

**Respuesta `200 OK`:**
```json
[
  {
    "id": 7,
    "sessionType": "SYSTEM_STARTED",
    "totalPours": 5,
    "averageTemperature": 78.3,
    "timestamp": "2024-06-15T14:00:00Z"
  },
  ...
]
```

---

### `GET /sessions/latest`
Devuelve la sesión más reciente.

**Respuesta `200 OK`:** igual al objeto de arriba.
**Respuesta `404 Not Found`:** si no hay sesiones.

---

## Métricas `/metrics`

Métricas calculadas por algoritmos internos (promedio, mediana de temperatura). **No se crean por REST** — las genera el backend automáticamente.

### `GET /metrics`
Devuelve todas las métricas, de la más reciente a la más antigua.

**Respuesta `200 OK`:**
```json
[
  {
    "id": 1,
    "type": "AVERAGE_TEMPERATURE",   // AVERAGE_TEMPERATURE | MEDIAN_TEMPERATURE
    "value": 76.4,
    "unit": "°C",
    "createdAt": "2024-06-15T14:35:00Z"
  },
  ...
]
```

---

### `GET /metrics/type/{type}`
Devuelve todas las métricas de un tipo específico.

**Path param:** `type` — `AVERAGE_TEMPERATURE` o `MEDIAN_TEMPERATURE`

**Respuesta `200 OK`:** lista igual a la de arriba, filtrada por tipo.

---

### `GET /metrics/latest/{type}`
Devuelve la métrica más reciente de un tipo específico.

**Path param:** `type` — `AVERAGE_TEMPERATURE` o `MEDIAN_TEMPERATURE`

**Respuesta `200 OK`:** igual al objeto de arriba.
**Respuesta `404 Not Found`:** si no hay métricas de ese tipo.

---

## Enums de referencia

| Enum | Valores |
|---|---|
| `EventType` | `HEATING_STARTED`, `HEATING_STOPPED` |
| `SessionType` | `SYSTEM_STARTED`, `SYSTEM_STOPPED` |
| `AnomalyType` | `NONE`, `DROP_WHILE_HEATING`, `OVERSHOOT` |
| `MetricType` | `AVERAGE_TEMPERATURE`, `MEDIAN_TEMPERATURE` |

---

## Notas

- Los timestamps están en formato **ISO 8601 UTC** (`Instant`).
- El campo `anomaly` en telemetría lo calcula el backend automáticamente — el ESP32 no lo envía.
- Las métricas las dispara el backend internamente cuando se guarda nueva telemetría; no hay endpoint de creación.
- CORS habilitado para `http://localhost:3000` (frontend de desarrollo).