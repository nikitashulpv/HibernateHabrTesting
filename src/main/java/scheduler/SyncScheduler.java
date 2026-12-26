package scheduler;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Планировщик периодического запуска задачи синхронизации.
 * Инкапсулирует ScheduledExecutorService.
 */
public class SyncScheduler {

    private static final Logger logger = LogManager.getLogger(SyncScheduler.class);

    private final ScheduledExecutorService executor;

    public SyncScheduler() {
        this.executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "habr-sync-scheduler");
            t.setDaemon(false);
            return t;
        });
    }

    /**
     * Запускает задачу с фиксированной задержкой:
     * первая — сразу (initialDelay), последующие — через delay после окончания предыдущей.
     *
     * @param task         задача
     * @param initialDelay начальная задержка
     * @param delay        задержка между запусками
     * @param unit         единица измерения
     */
    public void schedule(Runnable task, long initialDelay, long delay, TimeUnit unit) {
        logger.info("Планировщик запущен. initialDelay={} {}, delay={} {}",
                initialDelay, unit, delay, unit);

        Runnable safeTask = () -> {
            try {
                task.run();
            } catch (Exception e) {
                logger.error("Ошибка в задаче планировщика: {}", e.getMessage(), e);
            }
        };

        executor.scheduleWithFixedDelay(safeTask, initialDelay, delay, unit);
    }

    /** Останавливает планировщик. */
    public void shutdown() {
        logger.info("Остановка планировщика...");
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}