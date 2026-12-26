# Тесты маппера PublicationMapper

**Тесты:** Модульные, без БД, без Hibernate, без планировщика

PublicationMapper преобразует ParsedPublicationDto в сущности Publication, Info, Author, Category и обновляет существующие сущности. Создаётся реальный PublicationMapper

## Тестовые сценарии
### 1. shouldCreatePublicationWithBidirectionalRelations
**Тест:** Проверка корректности создания сущности Publication, должны
корректно устанавливаться двусторонние связи

**Ход теста:**
1. Создаётся DTO (title, publishedAt, readingTime, viewsCount, previewText, imageUrl, fullTextUrl)
2. Через toAuthorEntity и toCategoryEntity создаются Author и две Category
3. Вызывается toPublicationEntity(dto, author, categories)
4. Проверяется:
   - все поля Publication совпадают с DTO;
   - publication.getInfo() != null;
   - publication.getInfo().getPublication() == publication;
   - publication.getInfo().getImageUrl() и getFullTextUrl() совпадают с DTO;
   - publication.getAuthor() == author;
   - publication.getCategories() содержит обе категории

**Ожидаемый результат:** все поля заполнены, обе стороны @OneToOne синхронизированы

### 2. shouldUpdatePublicationWithoutLosingPrimaryKey
**Тест:** Обновление полей существующей статьи должно выполняться без потери первичного ключа

**Ход теста:**
1. Создаётся Publication с id = 42L и Info с id = 7L, связанные друг с другом
2. Создаётся DTO с новыми полями
3. Вызывается updatePublicationEntity(existing, dto, author, categories)
4. Проверяется:
   - existing.getId() == 42L - id не потерян;
   - existing.getInfo().getId() == 7L - id у Info не потерян;
   - поля title, publishedAt, readingTime, viewsCount, previewText обновились;
   - existing.getInfo() - тот же самый объект (assertSame), а не новый;
   - imageUrl и fullTextUrl в Info обновились;
   - assertSame(existing, existing.getInfo().getPublication()) - обратная связь сохранилась;
   - author и categories установлены

**Ожидаемый результат:** id сохранены, поля обновлены, Info обновлена