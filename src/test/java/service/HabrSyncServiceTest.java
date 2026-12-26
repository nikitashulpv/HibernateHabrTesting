package service;

import dto.ParsedPublicationDto;
import entity.Author;
import entity.Category;
import entity.Info;
import entity.Publication;
import mapper.PublicationMapper;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.AuthorRepository;
import repository.CategoryRepository;
import repository.PublicationRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HabrSyncServiceTest {

    @Mock private SessionFactory sessionFactory;
    @Mock private Session session;
    @Mock private Transaction transaction;
    @Mock private AuthorRepository authorRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private PublicationRepository publicationRepository;

    @Spy
    private PublicationMapper publicationMapper = new PublicationMapper();

    private HabrSyncService syncService;

    @BeforeEach
    void setUp() {
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.beginTransaction()).thenReturn(transaction);

        syncService = new HabrSyncService(
                sessionFactory,
                authorRepository,
                categoryRepository,
                publicationRepository,
                publicationMapper
        );
    }

    private ParsedPublicationDto.ParsedAuthorDto authorDto() {
        return new ParsedPublicationDto.ParsedAuthorDto(
                "habr_user", "Иван Иванов", new BigDecimal("12.5"), 100
        );
    }

    private ParsedPublicationDto.ParsedCategoryDto categoryDto(String slug, String title) {
        return new ParsedPublicationDto.ParsedCategoryDto(slug, title);
    }

    private ParsedPublicationDto publicationDto() {
        return new ParsedPublicationDto(
                "Заголовок статьи",
                LocalDateTime.of(2026, 12, 15, 10, 0),
                7,
                500,
                "Превью текст",
                "https://example.com/image.jpg",
                "https://example.com/full",
                authorDto(),
                List.of(categoryDto("java", "Java"))
        );
    }

    @Test
    @DisplayName("Сохраняет новые сущности, если их нет в БД, и фиксирует транзакцию")
    void shouldSaveNewEntitiesAndCommitTransaction() {
        ParsedPublicationDto dto = publicationDto();

        when(authorRepository.findByNickname("habr_user")).thenReturn(Optional.empty());
        when(authorRepository.save(any(Author.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(categoryRepository.findBySlug("java")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(publicationRepository.findByFullTextUrl("https://example.com/full"))
                .thenReturn(Optional.empty());
        when(publicationRepository.save(any(Publication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        syncService.saveOrUpdateArticles(List.of(dto));

        verify(authorRepository).save(any(Author.class));
        verify(categoryRepository).save(any(Category.class));
        verify(publicationRepository).save(any(Publication.class));

        verify(transaction).commit();
        verify(transaction, never()).rollback();
    }

    @Test
    @DisplayName("Обновляет существующую статью без создания дубликатов")
    void shouldUpdateExistingArticleWithoutDuplicates() {
        ParsedPublicationDto dto = publicationDto();

        Author existingAuthor = new Author();
        existingAuthor.setId(1L);
        existingAuthor.setNickname("habr_user");

        Category existingCategory = new Category();
        existingCategory.setId(2L);
        existingCategory.setSlug("java");

        Publication existingPublication = new Publication();
        existingPublication.setId(3L);

        Info existingInfo = new Info();
        existingInfo.setId(7L);
        existingInfo.setPublication(existingPublication);
        existingPublication.setInfo(existingInfo);

        when(authorRepository.findByNickname("habr_user"))
                .thenReturn(Optional.of(existingAuthor));
        when(categoryRepository.findBySlug("java"))
                .thenReturn(Optional.of(existingCategory));
        when(publicationRepository.findByFullTextUrl("https://example.com/full"))
                .thenReturn(Optional.of(existingPublication));

        syncService.saveOrUpdateArticles(List.of(dto));

        verify(authorRepository, never()).save(any(Author.class));
        verify(categoryRepository, never()).save(any(Category.class));
        verify(publicationRepository, never()).save(any(Publication.class));

        assertEquals(3L, existingPublication.getId());
        assertEquals("Заголовок статьи", existingPublication.getTitle());
        assertEquals(500, existingPublication.getViewsCount());

        assertSame(existingInfo, existingPublication.getInfo());
        assertEquals(7L, existingPublication.getInfo().getId());
        assertEquals("https://example.com/full", existingPublication.getInfo().getFullTextUrl());

        verify(transaction).commit();
        verify(transaction, never()).rollback();
    }

    @Test
    @DisplayName("Откатывает транзакцию при ошибке во время сохранения")
    void shouldRollbackTransactionOnError() {
        ParsedPublicationDto dto = publicationDto();

        when(authorRepository.findByNickname("habr_user")).thenReturn(Optional.empty());
        when(authorRepository.save(any(Author.class)))
                .thenThrow(new RuntimeException("DB failure"));

        when(transaction.isActive()).thenReturn(true);

        syncService.saveOrUpdateArticles(List.of(dto));

        verify(transaction).rollback();
        verify(transaction, never()).commit();

        verify(publicationRepository, never()).save(any(Publication.class));
    }
}