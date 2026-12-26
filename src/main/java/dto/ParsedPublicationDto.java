package dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO для передачи данных о публикации от парсера мапперу
 * @param title        заголовок публикации
 * @param publishedAt  дата и время публикации
 * @param readingTime  время чтения в минутах
 * @param viewsCount   количество просмотров
 * @param previewText  текст превью
 * @param imageUrl     URL изображения
 * @param fullTextUrl  URL полной статьи
 * @param author       автор публикации
 * @param categories   список категорий
 */
public record ParsedPublicationDto(
        String title,
        LocalDateTime publishedAt,
        Integer readingTime,
        Integer viewsCount,
        String previewText,
        String imageUrl,
        String fullTextUrl,
        ParsedAuthorDto author,
        List<ParsedCategoryDto> categories
) {
    /**
     * DTO автора публикации
     * @param nickname       ник автора
     * @param name           полное имя
     * @param rating         рейтинг
     * @param followersCount количество подписчиков
     */
    public record ParsedAuthorDto(
            String nickname,
            String name,
            BigDecimal rating,
            Integer followersCount
    ) {}

    /**
     * DTO категории
     * @param slug  идентификатор категории в URL
     * @param title название категории
     */
    public record ParsedCategoryDto(
            String slug,
            String title
    ) {}
}