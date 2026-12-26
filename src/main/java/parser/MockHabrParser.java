package parser;

import dto.ParsedPublicationDto;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class MockHabrParser implements HabrParser {

    private static final Logger logger = LogManager.getLogger(MockHabrParser.class);

    @Override
    public List<ParsedPublicationDto> parseArticles() {
        logger.info("MockHabrParser: Генерация тестовых данных");

        ParsedPublicationDto.ParsedAuthorDto author1 = new ParsedPublicationDto.ParsedAuthorDto(
                "ivan_dev", "Иван Иванов", new BigDecimal("4.85"), 1200
        );

        ParsedPublicationDto.ParsedCategoryDto catJava = new ParsedPublicationDto.ParsedCategoryDto(
                "java", "Разработка на Java"
        );
        ParsedPublicationDto.ParsedCategoryDto catHibernate = new ParsedPublicationDto.ParsedCategoryDto(
                "hibernate", "Hibernate"
        );

        ParsedPublicationDto article1 = new ParsedPublicationDto(
                "Введение в Hibernate",
                LocalDateTime.now().minusDays(2),
                15,
                500,
                "Это тестовое превью для статьи про Hibernate...",
                "https://habr.com/images/hibernate.jpg",
                "https://habr.com/ru/articles/1001/",
                author1,
                List.of(catJava, catHibernate)
        );

        ParsedPublicationDto.ParsedAuthorDto author2 = new ParsedPublicationDto.ParsedAuthorDto(
                "maria_qa", "Мария Смирнова", new BigDecimal("4.10"), 340
        );

        ParsedPublicationDto article2 = new ParsedPublicationDto(
                "Как пройти собеседование на Java-разработчика",
                LocalDateTime.now().minusDays(1),
                10,
                1200,
                "Секреты успешного прохождения интервью...",
                "https://habr.com/images/interview.jpg",
                "https://habr.com/ru/articles/1002/",
                author2,
                List.of(catJava)
        );

        logger.info("MockHabrParser: Сгенерировано {} статей.", 2);
        return List.of(article1, article2);
    }
}