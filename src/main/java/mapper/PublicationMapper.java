package mapper;

import dto.ParsedPublicationDto;
import entity.Author;
import entity.Category;
import entity.Info;
import entity.Publication;

import java.util.Set;

/**
 * Преобразует DTO в сущности БД и обновляет существующие сущности данными из DTO
 */
public class PublicationMapper {
    /**
     * Создаёт сущность Author из DTO автора
     * @param dto DTO автора
     * @return новая сущность Author
     */
    public Author toAuthorEntity(ParsedPublicationDto.ParsedAuthorDto dto) {
        if (dto == null) {
            return null;
        }
        Author author = new Author();
        author.setNickname(dto.nickname());
        author.setName(dto.name());
        author.setRating(dto.rating());
        author.setFollowersCount(dto.followersCount());
        return author;
    }

    /**
     * Создаёт сущность Category из DTO категории
     * @param dto DTO категории
     * @return новая сущность Category
     */
    public Category toCategoryEntity(ParsedPublicationDto.ParsedCategoryDto dto) {
        if (dto == null) {
            return null;
        }
        Category category = new Category();
        category.setSlug(dto.slug());
        category.setTitle(dto.title());
        return category;
    }

    /**
     * Создаёт сущность Publication вместе с Info, автором и категориями
     * @param dto        DTO публикации
     * @param author     сущность автора
     * @param categories набор категорий
     * @return новая сущность Publication
     */
    public Publication toPublicationEntity(ParsedPublicationDto dto, Author author, Set<Category> categories) {
        if (dto == null) {
            return null;
        }

        Publication publication = new Publication();
        publication.setTitle(dto.title());
        publication.setPublishedAt(dto.publishedAt());
        publication.setReadingTime(dto.readingTime());
        publication.setViewsCount(dto.viewsCount());
        publication.setPreviewText(dto.previewText());

        // Создание Info
        Info info = new Info();
        info.setImageUrl(dto.imageUrl());
        info.setFullTextUrl(dto.fullTextUrl());

        // Связь @OneToOne
        publication.setInfo(info);
        info.setPublication(publication);

        // Автор и категории
        publication.setAuthor(author);
        publication.setCategories(categories);

        return publication;
    }

    /**
     * Обновляет поля существующего автора данными из DTO
     * @param author существующая сущность автора
     * @param dto    DTO автора
     */
    public void updateAuthorEntity(Author author, ParsedPublicationDto.ParsedAuthorDto dto) {
        author.setName(dto.name());
        author.setRating(dto.rating());
        author.setFollowersCount(dto.followersCount());
    }

    /**
     * Обновляет поля существующей категории данными из DTO
     * @param category существующая сущность категории
     * @param dto      DTO категории
     */
    public void updateCategoryEntity(Category category, ParsedPublicationDto.ParsedCategoryDto dto) {
        category.setTitle(dto.title());
    }

    /**
     * Обновляет существующую публикацию данными из DTO
     * Если Info ещё нет, то создаёт её
     * @param publication существующая публикация
     * @param dto         DTO публикации
     * @param author      сущность автора
     * @param categories  набор категорий
     */
    public void updatePublicationEntity(Publication publication, ParsedPublicationDto dto, Author author, Set<Category> categories) {
        publication.setTitle(dto.title());
        publication.setPublishedAt(dto.publishedAt());
        publication.setReadingTime(dto.readingTime());
        publication.setViewsCount(dto.viewsCount());
        publication.setPreviewText(dto.previewText());
        publication.setAuthor(author);
        publication.setCategories(categories);

        if (publication.getInfo() == null) {
            Info info = new Info();
            info.setPublication(publication);
            publication.setInfo(info);
        }
        publication.getInfo().setImageUrl(dto.imageUrl());
        publication.getInfo().setFullTextUrl(dto.fullTextUrl());
    }
}