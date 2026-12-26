package integration;

import dto.ParsedPublicationDto;
import mapper.PublicationMapper;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.*;

import repository.AuthorRepository;
import repository.CategoryRepository;
import repository.PublicationRepository;
import service.HabrSyncService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Интеграционные тесты связки: Маппер + Сервис + Репозитории + Hibernate + H2.
 * Использует отдельный hibernate.cfg.xml из src/test/resources.
 */
class HabrSyncIntegrationTest {

    private static SessionFactory sessionFactory;
    private AuthorRepository authorRepository;
    private CategoryRepository categoryRepository;
    private PublicationRepository publicationRepository;
    private PublicationMapper publicationMapper;
    private HabrSyncService syncService;

    @BeforeAll
    static void initFactory() {
        sessionFactory = new Configuration()
                .configure()
                .buildSessionFactory();
    }

    @AfterAll
    static void closeFactory() {
        if (sessionFactory != null) sessionFactory.close();
    }

    @BeforeEach
    void setUp() {
        authorRepository = new AuthorRepository(sessionFactory);
        categoryRepository = new CategoryRepository(sessionFactory);
        publicationRepository = new PublicationRepository(sessionFactory);
        publicationMapper = new PublicationMapper();
        syncService = new HabrSyncService(
                sessionFactory,
                authorRepository,
                categoryRepository,
                publicationRepository,
                publicationMapper
        );

        // Очищаем таблицы перед каждым тестом
        inTransaction(() -> {
            var session = sessionFactory.getCurrentSession();
            session.createNativeQuery("DELETE FROM publication_categories").executeUpdate();
            session.createNativeQuery("DELETE FROM infos").executeUpdate();
            session.createNativeQuery("DELETE FROM publications").executeUpdate();
            session.createNativeQuery("DELETE FROM categories").executeUpdate();
            session.createNativeQuery("DELETE FROM authors").executeUpdate();
            return null;
        });
    }

    private <T> T inTransaction(Supplier<T> action) {
        var session = sessionFactory.getCurrentSession();
        var tx = session.beginTransaction();
        try {
            T result = action.get();
            tx.commit();
            return result;
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        }
    }

    private void inTransaction(Runnable action) {
        inTransaction(() -> { action.run(); return null; });
    }

    private long count(String table) {
        return inTransaction(() -> {
            Object result = sessionFactory.getCurrentSession()
                    .createNativeQuery("SELECT COUNT(*) FROM " + table)
                    .getSingleResult();
            return ((Number) result).longValue();
        });
    }

    private ParsedPublicationDto dto(String url, String title,
                                     String authorNick, String categorySlug,
                                     int views) {
        var author = new ParsedPublicationDto.ParsedAuthorDto(
                authorNick, "Имя " + authorNick, new BigDecimal("4.50"), 100);
        var category = new ParsedPublicationDto.ParsedCategoryDto(
                categorySlug, "Категория " + categorySlug);
        return new ParsedPublicationDto(
                title,
                LocalDateTime.now(),
                5,
                views,
                "Превью: " + title,
                "https://img.example/" + url.hashCode() + ".jpg",
                url,
                author,
                List.of(category)
        );
    }

    // ==================== 1. ТЕСТ ПЕРВИЧНОГО СОХРАНЕНИЯ (INSERT) ====================

    @Test
    void testInitialInsert_noDuplicateSharedAuthorAndCategory() {
        var dto1 = dto("https://habr.com/ru/articles/1001/", "Статья 1", "ivan_dev", "java", 100);
        var dto2 = dto("https://habr.com/ru/articles/1002/", "Статья 2", "ivan_dev", "java", 200);

        syncService.saveOrUpdateArticles(List.of(dto1, dto2));

        assertEquals(2, count("publications"), "Должно быть 2 публикации");
        assertEquals(2, count("infos"), "Должно быть 2 Info");
        assertEquals(1, count("authors"), "Автор должен быть один (без дублирования)");
        assertEquals(1, count("categories"), "Категория должна быть одна (без дублирования)");
        assertEquals(2, count("publication_categories"), "Должно быть 2 связи");

        var authors = inTransaction(authorRepository::findAll);
        assertEquals(1, authors.size());
        assertEquals("ivan_dev", authors.get(0).getNickname());

        var categories = inTransaction(categoryRepository::findAll);
        assertEquals(1, categories.size());
        assertEquals("java", categories.get(0).getSlug());
    }

    // ==================== 2. ТЕСТ ПОВТОРНОЙ СИНХРОНИЗАЦИИ (UPDATE / IDEMPOTENCY) ====================

    @Test
    void testRepeatedSync_updatesViewsAndRating_noDuplicates() {
        var dto1 = dto("https://habr.com/ru/articles/2001/", "Статья", "petr_dev", "hibernate", 100);
        syncService.saveOrUpdateArticles(List.of(dto1));

        assertEquals(1, count("publications"));
        assertEquals(1, count("authors"));

        var authorUpdated = new ParsedPublicationDto.ParsedAuthorDto(
                "petr_dev", "Имя petr_dev", new BigDecimal("9.99"), 999);
        var categoryUpdated = new ParsedPublicationDto.ParsedCategoryDto(
                "hibernate", "Категория hibernate");
        var dto2 = new ParsedPublicationDto(
                "Статья", LocalDateTime.now(), 5,
                777,
                "Превью: Статья", "https://img.example/2.jpg",
                "https://habr.com/ru/articles/2001/",
                authorUpdated,
                List.of(categoryUpdated)
        );

        syncService.saveOrUpdateArticles(List.of(dto2));

        assertEquals(1, count("publications"), "Публикация не должна дублироваться");
        assertEquals(1, count("infos"), "Info не должна дублироваться");
        assertEquals(1, count("authors"), "Автор не должен дублироваться");
        assertEquals(1, count("categories"), "Категория не должна дублироваться");

        var allPubs = inTransaction(publicationRepository::findAllWithDetails);
        assertEquals(1, allPubs.size());
        assertEquals(777, allPubs.get(0).getViewsCount(), "Views должны обновиться");

        var allAuthors = inTransaction(authorRepository::findAll);
        assertEquals(new BigDecimal("9.99"), allAuthors.get(0).getRating(), "Рейтинг должен обновиться");
        assertEquals(999, allAuthors.get(0).getFollowersCount(), "Подписчики должны обновиться");
    }

    // ==================== 3. ТЕСТ ОТКАТА ТРАНЗАКЦИИ (ROLLBACK) ====================

    @Test
    void testRollback_onInvalidData_noOrphanRecords() {
        var badAuthor = new ParsedPublicationDto.ParsedAuthorDto(
                null, null, null, null);
        var badCategory = new ParsedPublicationDto.ParsedCategoryDto(
                null, "Категория");
        var badDto = new ParsedPublicationDto(
                "Плохая статья", LocalDateTime.now(), 1, 1,
                "Превью", null, "https://habr.com/ru/articles/3001/",
                badAuthor, List.of(badCategory));

        assertDoesNotThrow(() -> syncService.saveOrUpdateArticles(List.of(badDto)));

        assertEquals(0, count("publications"), "Публикаций не должно быть");
        assertEquals(0, count("infos"), "Info не должно быть");
        assertEquals(0, count("authors"), "Авторов не должно быть");
        assertEquals(0, count("categories"), "Категорий не должно быть");
        assertEquals(0, count("publication_categories"), "Связей не должно быть");
    }
}