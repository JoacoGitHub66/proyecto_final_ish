import {
  EventResponse,
  HistoryRow,
  MateDeviceState,
  MateSessionResponse,
  TelemetryResponse,
} from "@/types/telemetry"
import { StatusContext } from "@/strategy/context"
import { stateMate } from "@/strategy/stateMate"

let telemetryId = 1
let eventId = 1
let sessionId = 1

let temperature = 15
let targetTemperature = 78
let waterLevel = 85
let pourCount = 3
let isHeating = true

const statusContext = new StatusContext(new stateMate())

const historyRows: HistoryRow[] = [
  { timestamp: "16:43:08", temperatureC: 30.5, temperaturaObjetivoC: 78, status: "calentando" },
  { timestamp: "16:43:03", temperatureC: 40.6, temperaturaObjetivoC: 78, status: "calentando" },
  { timestamp: "16:42:58", temperatureC: 1.9, temperaturaObjetivoC: 78, status: "calentando" },
  { timestamp: "16:42:53", temperatureC: 90.9, temperaturaObjetivoC: 75, status: "listo" },
  { timestamp: "16:42:48", temperatureC: 70.0, temperaturaObjetivoC: 75, status: "casi listo" },
]

const events: EventResponse[] = [
  { id: eventId++, type: "HEATING_STARTED", timestamp: "16:35:00" },
  { id: eventId++, type: "HEATING_STOPPED", timestamp: "16:41:30" },
  { id: eventId++, type: "HEATING_STARTED", timestamp: "16:42:55" },
]

let activeSession: MateSessionResponse = {
  id: sessionId,
  sessionType: "SYSTEM_STARTED",
  totalPours: pourCount,
  createdAt: new Date().toISOString(),
}

let latestEvent: EventResponse | null = events[0]

// Este sería el ciclo que sigue en bucle la página.
const temperatureLoop = [60, 61, 62, 63, 64, 65, 66, 67, 68, 69, 70, 71, 72, 73, 74, 75, 76, 77, 78, 79, 80]
let loopIndex = 0

const formatTime = (date: Date) =>
  `${date.getHours()}:${String(date.getMinutes()).padStart(2, "0")}:${String(date.getSeconds()).padStart(2, "0")}`

export async function getLiveData(): Promise<MateDeviceState> {
  temperature = temperatureLoop[loopIndex]
  loopIndex = (loopIndex + 1) % temperatureLoop.length

  isHeating = temperature < targetTemperature

  latestEvent = {
    id: eventId++,
    type: isHeating ? "HEATING_STARTED" : "HEATING_STOPPED",
    timestamp: new Date().toISOString(),
  }

  events.unshift(latestEvent)

  const currentTelemetry: TelemetryResponse = {
    id: telemetryId++,
    temperature,
    targetTemperature,
    waterLevel,
    sessionId,
    createdAt: new Date().toISOString(),
  }

  return {
    currentTelemetry,
    latestEvent,
    activeSession: {
      ...activeSession,
      totalPours: pourCount,
    },
    isHeating,
  }
}

export async function getEvents(): Promise<EventResponse[]> {
  return events.slice(0, 5)
}

export async function getHistory(): Promise<HistoryRow[]> {
  return historyRows
}

export async function postPour(): Promise<void> {
  pourCount++
  activeSession = {
    ...activeSession,
    totalPours: pourCount,
  }

  const now = new Date()
  const status = statusContext.doSomething(
    temperature,
    targetTemperature
  )

  historyRows.unshift({
    timestamp: formatTime(now),
    temperatureC: temperature,
    temperaturaObjetivoC: targetTemperature,
    status,
  })
}
