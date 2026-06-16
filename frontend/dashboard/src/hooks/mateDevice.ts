import { useCallback, useEffect, useState } from "react"
import { apiClient } from "@/types/api-connect"
import { MateDeviceState } from "@/types/telemetry"

const EMPTY_DEVICE_STATE: MateDeviceState = {
  currentTelemetry: null,
  latestEvent: null,
  activeSession: null,
  isHeating: false,
}

export function useMateDevice() {
  const [state, setState] = useState<MateDeviceState>(EMPTY_DEVICE_STATE)
  const [isLoading, setIsLoading] = useState(true)
  const [isError, setIsError] = useState<unknown>(null)

  const fetchDeviceState = useCallback(async () => {
    try {
      const [telemetry, event, session] = await Promise.all([
        apiClient.getLatestTelemetry(),
        apiClient.getLatestEvent(),
        apiClient.getLatestSession(),
      ])

      setState({
        currentTelemetry: telemetry,
        latestEvent: event,
        activeSession: session,
        isHeating: event?.type === "HEATING_STARTED",
      })

      setIsError(null)
    } catch (error) {
      setIsError(error)
    } finally {
      setIsLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchDeviceState()

    const interval = setInterval(fetchDeviceState, 3000)

    return () => clearInterval(interval)
  }, [fetchDeviceState])

  const startNewSession = async () => {
    await apiClient.startSession()
    await fetchDeviceState()
  }

  const endCurrentSession = async (mates: number) => {
    await apiClient.finishSession(mates)
    await fetchDeviceState()
  }

  return {
    state,
    startNewSession,
    endCurrentSession,
    refresh: fetchDeviceState,
    isLoading,
    isError,
  }
}
