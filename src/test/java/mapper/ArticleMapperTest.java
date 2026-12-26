package mapper;

import dto.ParsedPublicationDto;
import entity.Author;
import entity.Category;
import entity.Info;
import entity.Publication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Модульные тесты для PublicationMapper
 */
class ArticleMapperTest {

    private PublicationMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new PublicationMapper();
    }

    private ParsedPublicationDto.ParsedAuthorDto authorDto() {
        return new ParsedPublicationDto.ParsedAuthorDto(
                "habr_user",
                "Иван Иванов",
                new BigDecimal("12.5"),
                100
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
                List.of(categoryDto("java", "Java"), categoryDto("spring", "Spring"))
        );
    }

    @Test
    @DisplayName("Создаёт Publication и корректно устанавливает двусторонние связи")
    void shouldCreatePublicationWithBidirectionalRelations() {
        ParsedPublicationDto dto = publicationDto();
        Author author = mapper.toAuthorEntity(dto.author());
        Category javaCat = mapper.toCategoryEntity(dto.categories().get(0));
        Category springCat = mapper.toCategoryEntity(dto.categories().get(1));
        Set<Category> categories = Set.of(javaCat, springCat);

        Publication publication = mapper.toPublicationEntity(dto, author, categories);

        assertNotNull(publication);
        assertEquals(dto.title(), publication.getTitle());
        assertEquals(dto.publishedAt(), publication.getPublishedAt());
        assertEquals(dto.readingTime(), publication.getReadingTime());
        assertEquals(dto.viewsCount(), publication.getViewsCount());
        assertEquals(dto.previewText(), publication.getPreviewText());

        Info info = publication.getInfo();
        assertNotNull(info, "Info должна быть создана");
        assertEquals(dto.imageUrl(), info.getImageUrl());
        assertEquals(dto.fullTextUrl(), info.getFullTextUrl());

        assertSame(publication, info.getPublication(),
                "Info.publication должна ссылаться на ту же Publication");
        assertSame(info, publication.getInfo(),
                "Publication.info должна ссылаться на ту же Info");

        assertSame(author, publication.getAuthor());
        assertEquals("habr_user", publication.getAuthor().getNickname());

        assertEquals(2, publication.getCategories().size());
        assertTrue(publication.getCategories().contains(javaCat));
        assertTrue(publication.getCategories().contains(springCat));
    }

    @Test
    @DisplayName("Обновляет поля, но сохраняет id и существующую Info")
    void shouldUpdatePublicationWithoutLosingPrimaryKey() {
        Publication existing = new Publication();
        existing.setId(42L);
        Info existingInfo = new Info();
        existingInfo.setId(7L);
        existingInfo.setPublication(existing);
        existing.setInfo(existingInfo);

        Author author = mapper.toAuthorEntity(authorDto());
        Set<Category> categories = Set.of(
                mapper.toCategoryEntity(categoryDto("java", "Java"))
        );

        ParsedPublicationDto updatedDto = new ParsedPublicationDto(
                "Обновлённый заголовок",
                LocalDateTime.of(2026, 12, 16, 12, 0),
                10,
                999,
                "Новое превью",
                "https://example.com/new-image.jpg",
                "https://example.com/new-full",
                authorDto(),
                List.of(categoryDto("java", "Java"))
        );

        mapper.updatePublicationEntity(existing, updatedDto, author, categories);

        assertEquals(42L, existing.getId(),
                "Первичный ключ Publication не должен меняться при обновлении");
        assertEquals(7L, existing.getInfo().getId(),
                "Первичный ключ Info не должен меняться при обновлении");

        assertEquals("Обновлённый заголовок", existing.getTitle());
        assertEquals(updatedDto.publishedAt(), existing.getPublishedAt());
        assertEquals(10, existing.getReadingTime());
        assertEquals(999, existing.getViewsCount());
        assertEquals("Новое превью", existing.getPreviewText());

        assertSame(existingInfo, existing.getInfo(),
                "Существующая Info должна обновляться, а не заменяться новой");
        assertEquals("https://example.com/new-image.jpg", existing.getInfo().getImageUrl());
        assertEquals("https://example.com/new-full", existing.getInfo().getFullTextUrl());
        assertSame(existing, existing.getInfo().getPublication(),
                "Двусторонняя связь Info, поэтому Publication должна сохраниться");

        assertSame(author, existing.getAuthor());
        assertEquals(1, existing.getCategories().size());
    }
}