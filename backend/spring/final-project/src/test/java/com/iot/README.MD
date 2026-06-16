# Tests — `src/test/java/com/iot`

El suite cubre la capa de servicios y listeners del sistema mediante **tests unitarios**. Se testean los algoritmos de detección de anomalías, el cálculo de métricas al cerrar sesión, la ingesta de telemetría y eventos, el ciclo de vida de sesiones y el mecanismo Observer. Cada clase de test trabaja sobre un único componente en aislamiento — sus dependencias (repositorios, servicios) se reemplazan por mocks.

## Stack

- **JUnit 5** — framework de testing
- **Mockito** — mocks e inyección de dependencias (`@Mock`, `@InjectMocks`)
- **AssertJ** — assertions expresivas (`assertThat`, `assertThatThrownBy`)

## Convenciones

**Nombrado:** `método_resultadoEsperado`

```
create_persistsEntityAndReturnsDto
findLatest_throwsWhenNoEventsExist
classify_returnsNoneWhenNoPreviousReadingExists
```

**Patrones usados:**
- **AAA (Arrange / Act / Assert)** — cada test prepara el estado, ejecuta la acción y verifica el resultado
- **`@BeforeEach`** — fixtures compartidos (entidades, DTOs, sesiones) para evitar repetición entre tests
- **`ArgumentCaptor`** — captura el objeto pasado a `save()` para verificar su contenido exacto (usado en listeners)

---

---

## `AnomalyDetectionServiceTest`

Cubre `classify()` (con repositorio mockeado) y `classifyPair()` (lógica pura, sin repositorio).

### `classify()`

| Test | Descripción | Resultado esperado |
|---|---|---|
| `classify_returnsNoneWhenNoPreviousReadingExists` | Sin lectura previa en la sesión | `NONE` |
| `classify_returnsDropWhileHeatingWhenTemperatureDropsBelowTarget` | Temp baja de 62 → 60 con objetivo 80 | `DROP_WHILE_HEATING` |
| `classify_returnsOvershootWhenTemperatureExceedsTargetPlusThreshold` | Temp sube de 80 → 83 con objetivo 80 | `OVERSHOOT` |
| `classify_returnsNoneForNormalTemperatureRiseDuringHeating` | Temp sube de 65 → 68 con objetivo 80 | `NONE` |

### `classifyPair()`

| Test | Descripción | Resultado esperado |
|---|---|---|
| `classifyPair_returnsDropWhileHeatingWhenDropOccursDuringHeating` | Par 61 → 59 con objetivo 70 | `DROP_WHILE_HEATING` |
| `classifyPair_returnsOvershootWhenCurrentExceedsTargetPlusThreshold` | Par 70 → 73 con objetivo 70 | `OVERSHOOT` |
| `classifyPair_returnsNoneWhenTemperatureRisesNormallyBelowTarget` | Par 60 → 63 con objetivo 80 | `NONE` |
| `classifyPair_returnsNoneWhenOvershootIsWithinThreshold` | Par 70 → 71.5 con objetivo 70 (overshoot 1.5 °C, bajo umbral) | `NONE` |
| `classifyPair_returnsNoneWhenDropOccursAfterTargetReached` | Par 70 → 69 con objetivo 70 (caída post-objetivo) | `NONE` |
| `classifyPair_returnsNoneWhenOvershootEqualsThresholdExactly` | Par 70 → 72 con objetivo 70 (exactamente en umbral) | `NONE` |
| `classifyPair_returnsOvershootJustAboveThreshold` | Par 70 → 72.01 con objetivo 70 (justo sobre umbral) | `OVERSHOOT` |

**Caso borde cubierto:** el umbral de 2.0 °C es exclusivo — exactamente 2.0 no clasifica como `OVERSHOOT`, 2.01 sí.

---

## `AverageTemperatureListenerTest`

Calcula el promedio de todas las temperaturas de la sesión.

| Test | Descripción | Resultado esperado |
|---|---|---|
| `onSessionClosed_Average` | Lecturas: 60, 80, 70, 90, 50 | `value = 70.0`, `type = AVERAGE_TEMPERATURE` |
| `onSessionClosed_computesAverageForSingleReading` | Una sola lectura: 50 | `value = 50.0` |
| `onSessionClosed_doesNothingWhenNoReadingsExist` | Lista vacía | `save()` nunca se llama |

**Caso borde cubierto:** lista vacía → no se guarda nada (evita división por cero).

---

## `MedianTemperatureListenerTest`

Calcula la mediana de todas las temperaturas de la sesión.

| Test | Descripción | Resultado esperado |
|---|---|---|
| `onSessionClosed_computesCorrectMedianForOddNumberOfReadings` | Lecturas: 10, 30, 20 → ordenadas [10, 20, 30] | `value = 20.0`, `type = MEDIAN_TEMPERATURE` |
| `onSessionClosed_computesCorrectMedianForEvenNumberOfReadings` | Lecturas: 10, 40, 20, 30 → ordenadas [10, 20, 30, 40] | `value = 25.0` (promedio de los dos del medio) |
| `onSessionClosed_computesMedianForSingleReading` | Una sola lectura: 55 | `value = 55.0` |
| `onSessionClosed_doesNothingWhenNoReadingsExist` | Lista vacía | `save()` nunca se llama |

**Caso borde cubierto:** cantidad par de lecturas → mediana como promedio de los dos valores centrales.

---

## `EventServiceTest`

| Test | Descripción | Resultado esperado |
|---|---|---|
| `create_persistsEntityAndReturnsDto` | Sesión activa existe, se ingesta evento `HEATING_STARTED` | DTO con `id = 1`, `type = HEATING_STARTED` |
| `findAll_returnsAllEventsMappedToDtos` | Repositorio devuelve 2 eventos | Lista de 2 DTOs en orden |
| `findAll_returnsEmptyListWhenNoEventsExist` | Repositorio devuelve lista vacía | Lista vacía |
| `findLatest_returnsDtoWhenEventExists` | Existe al menos un evento | DTO del evento más reciente |
| `findLatest_throwsWhenNoEventsExist` | No hay eventos | `RuntimeException("No events found")` |

---

## `MateSessionServiceTest`

Cubre el ciclo de vida de sesión y el mecanismo Observer (subscribe / unsubscribe / notify).

### Ciclo de vida

| Test | Descripción | Resultado esperado |
|---|---|---|
| `create_persistsEntityAndReturnsDtoWhenNoActiveSession` | No hay sesión activa | DTO con `id = 1`, `sessionType = SYSTEM_STARTED` |
| `create_throwsWhenActiveSessionAlreadyExists` | Ya existe sesión `SYSTEM_STARTED` | `RuntimeException("Session already exists")`, `save()` no se llama |
| `finishSession_stopsActiveSessionAndNotifiesObservers` | Hay sesión activa, se cierra con 5 cebadas | `save()` llamado una vez; observer notificado con `sessionId = 1` |
| `finishSession_throwsWhenNoActiveSession` | No hay sesión activa | `IllegalStateException("No active mate session found")`, observers no notificados |

### Observer

| Test | Descripción | Resultado esperado |
|---|---|---|
| `subscribe_addedObserverReceivesNotification` | Se registra un nuevo observer | Recibe `onSessionClosed()` al notificar |
| `unsubscribe_removedObserverDoesNotReceiveNotification` | Se elimina el observer | No recibe `onSessionClosed()` |
| `notifyObservers_notifiesAllRegisteredObservers` | Hay 2 observers registrados | Ambos reciben `onSessionClosed()` exactamente una vez |

---

## `MetricServiceTest`

| Test | Descripción | Resultado esperado |
|---|---|---|
| `save_persistsEntityAndReturnsDto` | Sesión activa existe, se guarda métrica | DTO con `type = AVERAGE_TEMPERATURE`, `value = 72.5`, `unit = "Celsius"` |
| `save_throwsWhenNoActiveSession` | No hay sesión activa | `IllegalStateException("No active mate session found.")`, `save()` no se llama |
| `findAll_returnsAllMetricsMappedToDtos` | Repositorio devuelve 2 métricas | Lista de 2 DTOs |
| `findAll_returnsEmptyListWhenNoMetricsExist` | Repositorio devuelve lista vacía | Lista vacía |
| `findByType_returnsMetricsOfGivenType` | Existe 1 métrica de tipo `AVERAGE_TEMPERATURE` | Lista con 1 DTO del tipo correcto |
| `findByType_returnsEmptyListWhenNoMetricsOfType` | No hay métricas de tipo `MEDIAN_TEMPERATURE` | Lista vacía |
| `findLatestByType_returnsDtoWhenMetricExists` | Existe métrica de tipo `AVERAGE_TEMPERATURE` | `Optional` presente con `id = 1` |
| `findLatestByType_returnsEmptyOptionalWhenNoMetricExists` | No hay métricas de tipo `MEDIAN_TEMPERATURE` | `Optional.empty()` |

---

## `TelemetryServiceTest`

| Test | Descripción | Resultado esperado |
|---|---|---|
| `create_persistsEntityAndReturnsDto` | Sesión activa, lectura 75 °C / objetivo 80 °C / nivel 60% | DTO con `anomaly = NONE`; `classify()` y `save()` llamados una vez |
| `create_throwsWhenNoActiveSessionExists` | No hay sesión activa | `IllegalStateException`; `classify()` y `save()` no se llaman |
| `findAll_returnsAllReadingsMappedToDtos` | Repositorio devuelve 2 lecturas | Lista de 2 DTOs en orden |
| `findAll_returnsEmptyListWhenNoReadingsExist` | Repositorio devuelve lista vacía | Lista vacía |
| `findLatest_returnsDtoWhenReadingExists` | Existe al menos una lectura | `Optional` presente con `id = 1` |
| `findLatest_returnsEmptyOptionalWhenNoReadingsExist` | No hay lecturas | `Optional.empty()` |