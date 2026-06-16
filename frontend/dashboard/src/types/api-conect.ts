import {
  TelemetryResponse,
  EventResponse,
  MateSessionResponse,
} from './telemetry'

const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL || 'http://localhost:8080'

// En desarrollo usamos mock por defecto para que puedas levantar el dashboard sin backend.
// Para usar backend real: NEXT_PUBLIC_USE_MOCK_API=false
const USE_MOCK_API =
  process.env.NEXT_PUBLIC_USE_MOCK_API === 'true' ||
  (process.env.NODE_ENV === 'development' && process.env.NEXT_PUBLIC_USE_MOCK_API !== 'false')

interface ApiClientContract {
  getLatestTelemetry(): Promise<TelemetryResponse | null>
  getLatestEvent(): Promise<EventResponse | null>
  getLatestSession(): Promise<MateSessionResponse | null>
  startSession(): Promise<MateSessionResponse>
  finishSession(totalPours: number): Promise<void>
}

class RealApiClient implements ApiClientContract {
  private async request<T>(
    endpoint: string,
    options?: RequestInit
  ): Promise<T> {
    const response = await fetch(`${BACKEND_URL}${endpoint}`, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...options?.headers,
      },
    })

    if (!response.ok) {
      const error = await response.text()
      throw new Error(`API Error ${response.status}: ${error}`)
    }

    if (response.status === 204) {
      return {} as T
    }

    return response.json()
  }

  async getLatestTelemetry(): Promise<TelemetryResponse | null> {
    try {
      return await this.request('/telemetry/latest')
    } catch (error) {
      if ((error as Error).message.includes('404')) return null
      throw error
    }
  }

  async getLatestEvent(): Promise<EventResponse | null> {
    try {
      return await this.request('/events/latest')
    } catch (error) {
      if ((error as Error).message.includes('404')) return null
      throw error
    }
  }

  async getLatestSession(): Promise<MateSessionResponse | null> {
    try {
      return await this.request('/sessions/latest')
    } catch (error) {
      if ((error as Error).message.includes('404')) return null
      throw error
    }
  }

  async startSession(): Promise<MateSessionResponse> {
    return this.request('/sessions', {
      method: 'POST',
      body: JSON.stringify({ sessionType: 'SYSTEM_STARTED' }),
    })
  }

  async finishSession(totalPours: number): Promise<void> {
    return this.request('/sessions/finish', {
      method: 'POST',
      body: JSON.stringify({
        sessionType: 'SYSTEM_STOPPED',
        totalPours,
      }),
    })
  }
}

class MockApiClient implements ApiClientContract {
  private telemetryId = 1
  private eventId = 1
  private sessionId = 1
  private loopIndex = 0
  private totalPours = 3
  private readonly targetTemperature = 78
  private readonly waterLevel = 85
  private latestTelemetry: TelemetryResponse | null = null
  private latestEvent: EventResponse | null = null
  private latestSession: MateSessionResponse = {
    id: this.sessionId,
    sessionType: 'SYSTEM_STARTED',
    totalPours: this.totalPours,
    createdAt: new Date().toISOString(),
  }

  private readonly temperatureLoop = [
    60, 61, 62, 63, 64, 65, 66, 67, 68, 69,
    70, 71, 72, 73, 74, 75, 76, 77, 78, 79, 80,
  ]

  async getLatestTelemetry(): Promise<TelemetryResponse | null> {
    const temperature = this.temperatureLoop[this.loopIndex]
    this.loopIndex = (this.loopIndex + 1) % this.temperatureLoop.length

    this.latestTelemetry = {
      id: this.telemetryId++,
      temperature,
      targetTemperature: this.targetTemperature,
      waterLevel: this.waterLevel,
      sessionId: this.sessionId,
      createdAt: new Date().toISOString(),
    }

    this.latestEvent = {
      id: this.eventId++,
      type: temperature < this.targetTemperature ? 'HEATING_STARTED' : 'HEATING_STOPPED',
      timestamp: new Date().toISOString(),
    }

    return this.latestTelemetry
  }

  async getLatestEvent(): Promise<EventResponse | null> {
    if (!this.latestEvent) {
      this.latestEvent = {
        id: this.eventId++,
        type: 'HEATING_STARTED',
        timestamp: new Date().toISOString(),
      }
    }

    return this.latestEvent
  }

  async getLatestSession(): Promise<MateSessionResponse | null> {
    return {
      ...this.latestSession,
      totalPours: this.totalPours,
    }
  }

  async startSession(): Promise<MateSessionResponse> {
    this.sessionId++
    this.totalPours = 0
    this.latestSession = {
      id: this.sessionId,
      sessionType: 'SYSTEM_STARTED',
      totalPours: this.totalPours,
      createdAt: new Date().toISOString(),
    }

    return this.latestSession
  }

  async finishSession(totalPours: number): Promise<void> {
    this.totalPours = totalPours
    this.latestSession = {
      id: this.sessionId,
      sessionType: 'SYSTEM_STOPPED',
      totalPours: this.totalPours,
      createdAt: new Date().toISOString(),
    }
  }
}

export const apiClient: ApiClientContract = USE_MOCK_API
  ? new MockApiClient()
  : new RealApiClient()
