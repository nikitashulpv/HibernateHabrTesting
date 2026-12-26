# Интеграционные тесты HabrSyncIntegrationTest

**Тесты:** интеграционные (H2 + Hibernate + реальные репозитории + реальный маппер + реальный сервис)

Связка Маппер + Сервис + Репозитории + Hibernate + H2.
Каждый тест перед запуском очищает таблицы в транзакции, чтобы тесты не влияли друг на друга

## Тестовые сценарии

### 1. testInitialInsert_noDuplicateSharedAuthorAndCategory
**Тест:** Тест первичного сохранения (Insert). Тест должен сохранять статьи без дублирования общих авторов и категорий

**Ход теста:**
1. Создаются два DTO: dto1 и dto2, у обоих author.nickname = "ivan_dev" и categories[0].slug = "java".
2. Вызывается syncService.saveOrUpdateArticles(List.of(dto1, dto2)).
3. Проверяется через COUNT(*):
   - publications = 2;
   - infos = 2;
   - authors = 1;
   - categories = 1;
   - publication_categories = 2.
4. Дополнительно: authorRepository.findAll() - 1 автор с nickname = "ivan_dev"; categoryRepository.findAll() - 1 категория со slug = "java"

**Ожидаемый результат:** автор и категория не продублированы, обе статьи сохранены, связи корректны

### 2. testRepeatedSync_updatesViewsAndRating_noDuplicates
**Тест:** Тест повторной синхронизации (Update / Idempotency). Тест должен обновлять просмотры и рейтинг при повторной синхронизации

**Ход теста:**
1. Создаётся DTO с views = 100, author.rating = 4.50 и сохраняется через syncService.saveOrUpdateArticles(List.of(dto1)).
2. Проверяется: publications = 1, authors = 1.
3. Создаётся второй DTO с тем же fullTextUrl, но views = 777, rating = 9.99, followersCount = 999, и сохраняется через syncService.saveOrUpdateArticles(List.of(dto2)).
4. Проверяется:
   - количество записей не изменилось: publications = 1, infos = 1, authors = 1, categories = 1;
   - publicationRepository.findAllWithDetails() - viewsCount == 777;
   - authorRepository.findAll() - rating == 9.99, followersCount == 999

**Ожидаемый результат:** данные обновлены и дубликатов нет

### 3. testRollback_onInvalidData_noOrphanRecords
**Тест:** Тест отката транзакции (Rollback). Тест, который должен откатывать
транзакцию при передаче некорректных данных. Нужно убедиться,
что ни в какие таблицы не попали «осиротевшие» записи.

**Ход теста:**
1. Создаётся плохой DTO: author.nickname = null, author.name = null, categories[0].slug = null - нарушение, так как nullable = false
2. Вызывается assertDoesNotThrow(() -> syncService.saveOrUpdateArticles(List.of(badDto))) - сервис ловит исключение внутри и делает rollback
3. Проверяется COUNT(*) во всех таблицах:
   - publications = 0;
   - infos = 0;
   - authors = 0;
   - categories = 0;
   - publication_categories = 0

**Ожидаемый результат:** ни одной записи не осталось, следовательно полный откат транзакции

## Вспомогательные методы
- inTransaction(Supplier<T>) и inTransaction(Runnable) - оборачивает вызов репозитория в транзакцию
- count(String table) - выполняет SELECT COUNT(*) FROM <table> в транзакции
- dto(...) - фабрика DTO для тестов
- setUp() - инициализирует репозитории, маппер, сервис и очищает таблицы