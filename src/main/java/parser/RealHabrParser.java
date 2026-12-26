package parser;

import dto.ParsedPublicationDto;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Парсер статей Хабра
 */
public class RealHabrParser implements HabrParser {

    private static final Logger logger = LogManager.getLogger(RealHabrParser.class);
    private static final ZoneId ZONE = ZoneId.of("Europe/Moscow");
    private static final String BASE_URL = "https://habr.com";
    private static final String ARTICLES_URL = "https://habr.com/ru/articles/";

    /**
     * Парсит список статей с главной страницы раздела статей
     * @return список DTO распарсенных публикаций
     */
    @Override
    public List<ParsedPublicationDto> parseArticles() {
        logger.info("Запуск реального парсера Habr");
        List<ParsedPublicationDto> result = new ArrayList<>();

        try {
            Document document = Jsoup.connect(ARTICLES_URL)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                    .timeout(15000)
                    .get();

            Elements articles = document.select("article.tm-articles-list__item");
            logger.info("Найдено статей на странице: {}", articles.size());

            for (Element article : articles) {
                try {
                    ParsedPublicationDto dto = parseArticle(article);
                    if (dto != null) {
                        result.add(dto);
                        logger.debug("Обработана статья: {}", dto.title());
                    }
                } catch (Exception e) {
                    logger.error("Ошибка обработки статьи: {}", e.getMessage());
                }
            }
        } catch (IOException e) {
            logger.error("Ошибка загрузки страницы Хабра: {}", e.getMessage());
        }

        logger.info("Парсер завершил работу. Собрано статей: {}", result.size());
        return result;
    }

    /**
     * Разбирает одну HTML статьи в DTO
     */
    private ParsedPublicationDto parseArticle(Element article) {
        String title = article.select("a.tm-title__link").text().trim();
        if (title.isEmpty()) return null;

        String href = article.select("a.tm-title__link").attr("href");
        String fullTextUrl = href.startsWith("http") ? href : BASE_URL + href;

        String dateStr = article.select("time").attr("datetime");
        LocalDateTime publishedAt = dateStr.isEmpty() ? LocalDateTime.now() : parseDate(dateStr);

        String readingStr = article.select("span.tm-article-reading-time__label").text();
        int readingTime = parseReadingTime(readingStr);

        String viewsStr = article.select("span.tm-icon-counter__value").text();
        int views = parseViews(viewsStr);

        String imageUrl = article.select("img.lead-image").attr("src");
        if (imageUrl != null && !imageUrl.isBlank() && !imageUrl.startsWith("http")) {
            imageUrl = BASE_URL + imageUrl;
        }

        String previewText = article.select("div.article-formatted-body p").text();

        Element authorLink = article.selectFirst("a.tm-user-info__username");
        String nickname = authorLink != null ? authorLink.text().trim() : "";
        if (nickname.isEmpty()) nickname = "unknown_" + Math.abs(fullTextUrl.hashCode());

        List<ParsedPublicationDto.ParsedCategoryDto> categories = loadCategories(fullTextUrl, title);

        ParsedPublicationDto.ParsedAuthorDto author =
                loadAuthorDetails(nickname, authorLink, fullTextUrl, title);

        return new ParsedPublicationDto(
                title,
                publishedAt,
                readingTime,
                views,
                previewText,
                imageUrl,
                fullTextUrl,
                author,
                categories
        );
    }

    /**
     * Загружает категории со страницы статьи и извлекает slug из href
     */
    private List<ParsedPublicationDto.ParsedCategoryDto> loadCategories(String url, String title) {
        List<ParsedPublicationDto.ParsedCategoryDto> categories = new ArrayList<>();
        try {
            Document articleDoc = fetch(url);

            Elements hubs = articleDoc.select(
                    "ul.tm-separated-list__list li.tm-separated-list__item a, " +
                            "a.tm-article-hubs__hub");

            for (Element hub : hubs) {
                String hubTitle = hub.text().trim();
                if (hubTitle.isEmpty()) continue;

                String hubHref = hub.attr("href");
                String slug = extractHubSlug(hubHref, hubTitle);
                categories.add(new ParsedPublicationDto.ParsedCategoryDto(slug, hubTitle));
            }
            sleep();
        } catch (IOException e) {
            logger.warn("Не удалось загрузить категории для '{}': {}", title, e.getMessage());
        }
        return categories;
    }

    /**
     * Добавляет данные автора со страницы профиля
     */
    private ParsedPublicationDto.ParsedAuthorDto loadAuthorDetails(
            String nickname, Element authorLink, String fallbackUrl, String title) {

        String authorUrl = null;
        if (authorLink != null) {
            String href = authorLink.attr("href");
            if (!href.isBlank()) {
                authorUrl = href.startsWith("http") ? href : BASE_URL + href;
            }
        }

        if (authorUrl != null) {
            try {
                Document authorDoc = fetch(authorUrl);

                String name = authorDoc.select("span.tm-user-snippet__title").text().trim();
                if (name.isEmpty()) name = nickname;

                String ratingText = authorDoc.select("div.author-item__rating").text();
                BigDecimal rating = parseBigDecimal(ratingText);

                String followersText = authorDoc.select(
                        "span.tm-user-snippet__stats-value, div.author-item__subscribers").text();
                int followers = parseCount(followersText);

                sleep();
                return new ParsedPublicationDto.ParsedAuthorDto(nickname, name, rating, followers);
            } catch (IOException e) {
                logger.warn("Не удалось загрузить профиль автора '{}' для '{}': {}",
                        nickname, title, e.getMessage());
            }
        }

        return new ParsedPublicationDto.ParsedAuthorDto(
                nickname, nickname, BigDecimal.ZERO, 0);
    }

    private Document fetch(String url) throws IOException {
        return Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .timeout(10000)
                .get();
    }

    private void sleep() {
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Извлекает slug хаба из href*/
    private String extractHubSlug(String href, String fallbackTitle) {
        if (href != null && !href.isBlank()) {
            String s = href.replaceAll(".*/hubs/([^/?#]+).*", "$1");
            if (!s.isBlank() && !s.equals(href)) return s.toLowerCase();
        }
        return fallbackTitle.toLowerCase().replaceAll("\\s+", "-");
    }

    /** Парсит дату в LocalDateTime*/
    private LocalDateTime parseDate(String s) {
        try {
            Instant instant = Instant.parse(s);
            return LocalDateTime.ofInstant(instant, ZONE);
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }

    /** Извлекает число минут из строки*/
    private int parseReadingTime(String s) {
        String digits = s.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }

    /** Парсит просмотры с учётом суффиксов */
    private int parseViews(String s) {
        if (s == null || s.isBlank()) return 0;
        s = s.trim();
        try {
            if (s.endsWith("K") || s.endsWith("К")) {
                return (int) (Double.parseDouble(s.replaceAll("[^0-9.]", "")) * 1000);
            }
            if (s.endsWith("M") || s.endsWith("М")) {
                return (int) (Double.parseDouble(s.replaceAll("[^0-9.]", "")) * 1_000_000);
            }
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            logger.warn("Не удалось распарсить просмотры: '{}'", s);
            return 0;
        }
    }

    /** Парсит счётчики */
    private int parseCount(String s) {
        if (s == null || s.isEmpty()) return 0;
        s = s.trim().replaceAll("[^0-9.,KkКкMmМм]", "");
        if (s.isEmpty()) return 0;
        try {
            double mult = 1;
            if (s.matches(".*[KkКк]$")) {
                mult = 1_000;
                s = s.substring(0, s.length() - 1);
            } else if (s.matches(".*[MmМм]$")) {
                mult = 1_000_000;
                s = s.substring(0, s.length() - 1);
            }
            return (int) (Double.parseDouble(s.replace(",", ".")) * mult);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Парсит рейтинг */
    private BigDecimal parseBigDecimal(String s) {
        if (s == null || s.isEmpty()) return BigDecimal.ZERO;
        String cleaned = s.replaceAll("[^0-9.,-]", "").replace(",", ".");
        if (cleaned.isEmpty()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}