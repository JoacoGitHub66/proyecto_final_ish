// Conexión compatible con el nuevo modelo de telemetría.
// Este archivo queda como wrapper por si alguna parte vieja del frontend todavía lo importa.

import { apiClient } from '@/types/api-connect'
import {
  EventResponse,
  HistoryRow,
  MateDeviceState,
  TelemetryResponse,
} from '@/types/telemetry'
import { StatusContext } from '@/strategy/context'
import { stateMate } from '@/strategy/stateMate'

const statusContext = new StatusContext(new stateMate())
const historyRows: HistoryRow[] = []

const formatTime = (date: Date) =>
  `${date.getHours()}:${String(date.getMinutes()).padStart(2, '0')}:${String(date.getSeconds()).padStart(2, '0')}`

export async function getLiveData(): Promise<MateDeviceState> {
  const [telemetry, event, session] = await Promise.all([
    apiClient.getLatestTelemetry(),
    apiClient.getLatestEvent(),
    apiClient.getLatestSession(),
  ])

  if (telemetry) {
    const status = statusContext.doSomething(
      telemetry.temperature,
      telemetry.targetTemperature
    )

    historyRows.unshift({
      timestamp: formatTime(new Date(telemetry.createdAt)),
      temperatureC: telemetry.temperature,
      temperaturaObjetivoC: telemetry.targetTemperature,
      status,
    })
  }

  return {
    currentTelemetry: telemetry,
    latestEvent: event,
    activeSession: session,
    isHeating: event?.type === 'HEATING_STARTED',
  }
}

export async function getEvents(): Promise<EventResponse[]> {
  const event = await apiClient.getLatestEvent()
  return event ? [event] : []
}

export async function getHistory(): Promise<HistoryRow[]> {
  return historyRows
}

// El nuevo api-connect no tiene endpoint POUR todavía.
// Se deja como compatibilidad para código viejo.
export async function postPour(): Promise<void> {
  const session = await apiClient.getLatestSession()
  await apiClient.finishSession((session?.totalPours ?? 0) + 1)
}

export type { TelemetryResponse, EventResponse, HistoryRow, MateDeviceState }
