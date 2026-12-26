package org.example;

import dto.ParsedPublicationDto;
import mapper.PublicationMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.h2.tools.Server;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import parser.HabrParser;
import parser.RealHabrParser;
import repository.AuthorRepository;
import repository.CategoryRepository;
import repository.PublicationRepository;
import scheduler.SyncScheduler;
import service.HabrSyncService;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class Main {

    private static final Logger logger = LogManager.getLogger(Main.class);

    /**
     * Точка входа: собирает зависимости (Hibernate, репозитории, маппер, сервис, парсер)
     * и запускает периодическую синхронизацию через {@link SyncScheduler}.
     */
    public static void main(String[] args) {
        logger.info("Запуск приложения...");

        // 1. H2 Web Console
        Server webServer = startH2Console();

        // 2. Hibernate + зависимости
        SessionFactory sessionFactory = new Configuration()
                .configure()
                .buildSessionFactory();

        AuthorRepository authorRepository = new AuthorRepository(sessionFactory);
        CategoryRepository categoryRepository = new CategoryRepository(sessionFactory);
        PublicationRepository publicationRepository = new PublicationRepository(sessionFactory);
        PublicationMapper publicationMapper = new PublicationMapper();

        HabrSyncService syncService = new HabrSyncService(
                sessionFactory,
                authorRepository,
                categoryRepository,
                publicationRepository,
                publicationMapper
        );

        // 3. Парсер
        HabrParser habrParser = new RealHabrParser();
        logger.info("Используется парсер: {}", habrParser.getClass().getSimpleName());

        // 4. Задача синхронизации
        Runnable syncTask = () -> {
            try {
                logger.info("Запуск задачи синхронизации");

                List<ParsedPublicationDto> parsedArticles = habrParser.parseArticles();

                if (!parsedArticles.isEmpty()) {
                    syncService.saveOrUpdateArticles(parsedArticles);
                    logger.info("[{}] Синхронизировано статей: {}", LocalDateTime.now(), parsedArticles.size());
                } else {
                    logger.info("[{}] Новых данных не получено.", LocalDateTime.now());
                }
            } catch (Exception e) {
                logger.error("Ошибка во время выполнения задачи по расписанию: {}", e.getMessage(), e);
            }
        };

        // 5. Планировщик (вынесен в отдельный класс)
        SyncScheduler scheduler = new SyncScheduler();
        scheduler.schedule(syncTask, 0, 5, TimeUnit.MINUTES);

        // 6. Graceful Shutdown
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("Остановка приложения, закрытие соединений");

            scheduler.shutdown();

            if (sessionFactory != null && !sessionFactory.isClosed()) {
                sessionFactory.close();
            }
            if (webServer != null && webServer.isRunning(false)) {
                webServer.stop();
            }
            logger.info("Ресурсы успешно освобождены.");
        }));
    }

    /** Запускает встроенную веб-консоль H2 на порту 8082. */
    private static Server startH2Console() {
        try {
            Server server = Server.createWebServer(
                    "-web", "-webAllowOthers", "-webPort", "8082").start();
            logger.info("H2 консоль доступна по адресу: {}", server.getURL());
            return server;
        } catch (SQLException e) {
            logger.error("Не удалось запустить H2 консоль: {}", e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }
}