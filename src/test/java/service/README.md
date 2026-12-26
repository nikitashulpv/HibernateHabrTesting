# Тесты сервиса HabrSyncService

**Тесты:** модульные с Mockito. Без реальной БД, без Hibernate, без планировщика

PublicationMapper, чтобы проверять, что сервис действительно вызывает методы маппера, а не подменяет их

## Тестовые сценарии
### 1. shouldSaveNewEntitiesAndCommitTransaction
**Тест:** Тест, который будет сохранять новые сущности, если их ещё нет в БД, и фиксировать транзакцию

**Ход теста:**
1. when(authorRepository.findByNickname("habr_user")).thenReturn(Optional.empty())
2. when(authorRepository.save(any(Author.class))).thenAnswer(inv -> inv.getArgument(0))
3. То же для categoryRepository.findBySlug("java") и publicationRepository.findByFullTextUrl("https://example.com/full")
4. Вызывается syncService.saveOrUpdateArticles(List.of(dto))
5. Проверяется:
   - verify(authorRepository).save(any(Author.class));
   - verify(categoryRepository).save(any(Category.class));
   - verify(publicationRepository).save(any(Publication.class));
   - verify(transaction).commit();
   - verify(transaction, never()).rollback()

**Ожидаемый результат:** все новые сущности сохранены, транзакция зафиксирована, rollback не вызывался

### 2. shouldUpdateExistingArticleWithoutDuplicates
**Тест:** Тест, который будет обновлять существующую статью без создания дубликатов

**Ход теста:**
1. Настраиваются моки: findByNickname -> Optional.of(existingAuthor), findBySlug -> Optional.of(existingCategory), findByFullTextUrl -> Optional.of(existingPublication)
2. У existingPublication есть id = 3L и Info с id = 7L
3. Вызывается syncService.saveOrUpdateArticles(List.of(dto))
4. Проверяется:
   - verify(authorRepository, never()).save(any());
   - verify(categoryRepository, never()).save(any());
   - verify(publicationRepository, never()).save(any()) - дубликаты не создаются;
   - existingPublication.getId() == 3L;
   - existingPublication.getTitle() и getViewsCount() обновились;
   - assertSame(existingInfo, existingPublication.getInfo()) - Info не пересоздана;
   - existingPublication.getInfo().getId() == 7L;
   - verify(transaction).commit();
   - verify(transaction, never()).rollback()

**Ожидаемый результат:** существующая статья обновлена, дубликатов нет, id сохранены

### 3. shouldRollbackTransactionOnError
**Тест:** Тест, который будет откатывать транзакцию (rollback) при
возникновении ошибки. То есть, если во время сохранения данных в
базу произошел сбой, сервис обязан отменить все незавершенные
изменения, чтобы не оставить в БД «сломанные» или неполные
данные.

**Ход теста:**
1. when(authorRepository.findByNickname("habr_user")).thenReturn(Optional.empty())
2. when(authorRepository.save(any(Author.class))).thenThrow(new RuntimeException("DB failure"))
3. when(transaction.isActive()).thenReturn(true) - в сервисе rollback вызывается только если транзакция активна
4. Вызывается syncService.saveOrUpdateArticles(List.of(dto)) - исключение ловится внутри сервиса, наружу не пробрасывается
5. Проверяется:
   - verify(transaction).rollback();
   - verify(transaction, never()).commit();
   - verify(publicationRepository, never()).save(any(Publication.class))

**Ожидаемый результат:** транзакция откачена, публикация не сохранялась