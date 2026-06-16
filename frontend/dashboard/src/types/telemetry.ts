// ===== TELEMETRY =====
export interface TelemetryRequest {
  temperature: number        // 0.0 – 100.0
  targetTemperature: number  // 10.0 – 90.0
  waterLevel: number         // 0.0 – 100.0
}

export interface TelemetryResponse {
  id: number
  temperature: number
  targetTemperature: number
  waterLevel: number
  sessionId: number          // ID de la sesión activa
  createdAt: string          // ISO 8601
}

// ===== EVENTS =====
export type EventType = 'HEATING_STARTED' | 'HEATING_STOPPED'

export interface EventRequest {
  type: EventType
}

export interface EventResponse {
  id: number
  type: EventType
  timestamp: string
}

// ===== MATE SESSION =====
export type SessionType = 'SYSTEM_STARTED' | 'SYSTEM_STOPPED'

export interface MateSessionRequest {
  sessionType: SessionType
  totalPours?: number | null
}

export interface MateSessionResponse {
  id: number
  sessionType: SessionType
  totalPours: number | null
  createdAt: string
}

// ===== ESTADO COMBINADO PARA EL DASHBOARD =====
export interface MateDeviceState {
  currentTelemetry: TelemetryResponse | null
  latestEvent: EventResponse | null
  activeSession: MateSessionResponse | null
  isHeating: boolean
}

// ===== FILA ADAPTADA PARA LA TABLA/PDF DEL FRONTEND =====
// El backend no necesita mandar esto así; lo usamos para conservar la tabla actual.
export interface HistoryRow {
  timestamp: string
  temperatureC: number
  temperaturaObjetivoC: number
  status: string
}
