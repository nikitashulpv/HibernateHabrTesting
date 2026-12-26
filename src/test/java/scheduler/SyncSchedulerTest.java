package scheduler;

import org.junit.jupiter.api.*;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты планировщика SyncScheduler.
 * Проверяют:
 * 1) периодичность вызова задачи;
 * 2) «живучесть» при сбоях (исключение в задаче не останавливает планировщик).
 */
class SyncSchedulerTest {

    private SyncScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new SyncScheduler();
    }

    @AfterEach
    void tearDown() {
        scheduler.shutdown();
    }

    // ==================== 1. ПЕРИОДИЧНОСТЬ ====================

    @Test
    void testPeriodicExecution_runsRepeatedly() throws InterruptedException {
        AtomicInteger counter = new AtomicInteger();
        List<Long> timestamps = new CopyOnWriteArrayList<>();
        CountDownLatch latch = new CountDownLatch(3);

        Runnable task = () -> {
            counter.incrementAndGet();
            timestamps.add(System.nanoTime());
            latch.countDown();
        };

        scheduler.schedule(task, 0, 200, TimeUnit.MILLISECONDS);

        boolean completed = latch.await(5, TimeUnit.SECONDS);
        assertTrue(completed, "Задача должна выполниться 3 раза за 5 секунд");
        assertEquals(3, counter.get(), "Счётчик должен быть равен 3");

        long gap1 = TimeUnit.NANOSECONDS.toMillis(timestamps.get(1) - timestamps.get(0));
        long gap2 = TimeUnit.NANOSECONDS.toMillis(timestamps.get(2) - timestamps.get(1));
        assertTrue(gap1 >= 150 && gap1 <= 1000,
                "Первый интервал должен быть около 200 мс, а был " + gap1 + " мс");
        assertTrue(gap2 >= 150 && gap2 <= 1000,
                "Второй интервал должен быть около 200 мс, а был " + gap2 + " мс");
    }

    // ==================== 2. ЖИВУЧЕСТЬ ПРИ СБОЯХ ====================

    @Test
    void testSurvivesOnException_inTaskRunsAgain() throws InterruptedException {
        AtomicInteger totalRuns = new AtomicInteger();
        AtomicInteger successfulRuns = new AtomicInteger();
        CountDownLatch successLatch = new CountDownLatch(2);

        Runnable task = () -> {
            int run = totalRuns.incrementAndGet();
            if (run == 1) {
                throw new RuntimeException("Имитация сбоя в первом цикле");
            }
            successfulRuns.incrementAndGet();
            successLatch.countDown();
        };

        scheduler.schedule(task, 0, 200, TimeUnit.MILLISECONDS);

        boolean ok = successLatch.await(5, TimeUnit.SECONDS);
        assertTrue(ok, "Планировщик должен продолжать запускать задачу после сбоя");
        assertTrue(totalRuns.get() >= 3,
                "Всего запусков должно быть >= 3, было: " + totalRuns.get());
        assertEquals(2, successfulRuns.get(),
                "Успешных запусков после сбоя должно быть 2");
    }
}