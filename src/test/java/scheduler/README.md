# Тесты планировщика `SyncScheduler`

**Тесты:** модульные тесты планировщика 

`SyncScheduler` - обёртка над `ScheduledExecutorService`
- периодический запуск задачи с фиксированной задержкой (`scheduleWithFixedDelay`)
- «живучесть» при сбоях - исключение внутри задачи не останавливает планировщик (задача обёрнута в `safeTask` с `try-catch`)

## Тестовые сценарии
### 1. `testPeriodicExecution_runsRepeatedly`
**Тест:** Периодичность вызова: планировщик запускает задачу повторно через заданный интервал времени.

**Ход теста:**
1. Создаются:
   - `AtomicInteger counter` - счётчик запусков;
   - `List<Long> timestamps` (`CopyOnWriteArrayList`) - временные метки;
   - `CountDownLatch(3)` - ждём 3 запуска
2. `Runnable task`: `counter.incrementAndGet()`, `timestamps.add(System.nanoTime())`, `latch.countDown()`
3. `scheduler.schedule(task, 0, 200, TimeUnit.MILLISECONDS)`
4. `assertTrue(latch.await(5, TimeUnit.SECONDS))` - задача выполнилась 3 раза за 5 секунд
5. Проверяется:
   - `counter.get() == 3`;
   - `gap1 = timestamps[1] - timestamps[0]` в пределах 150–1000 мс;
   - `gap2 = timestamps[2] - timestamps[1]` в пределах 150–1000 мс

**Ожидаемый результат:** задача выполнена 3 раза, интервалы примерно 200 мс

### 2. `testSurvivesOnException_inTaskRunsAgain`
**Тест:** «Живучесть» при сбоях: если в первом цикле произошла ошибка
(например, упал парсер или база данных), планировщик продолжает
запускать задачу в следующих циклах

**Ход теста:**
1. `Runnable task`: на 1-м запуске (`run == 1`) бросает `RuntimeException("Имитация сбоя в первом цикле")`, на последующих - успешен (`successfulRuns++`, `successLatch.countDown()`)
2. `scheduler.schedule(task, 0, 200, TimeUnit.MILLISECONDS)`
3. `assertTrue(successLatch.await(5, TimeUnit.SECONDS))` - ждём 2 успешных запуска после сбоя
4. Проверяется:
   - `totalRuns >= 3` (1 сбой + 2 успешных);
   - `successfulRuns == 2`

**Ожидаемый результат:** планировщик не остановился после первого исключения
