package service;

import dto.ParsedPublicationDto;
import entity.Author;
import entity.Category;
import entity.Publication;
import mapper.PublicationMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import repository.AuthorRepository;
import repository.CategoryRepository;
import repository.PublicationRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Сервис синхронизации статей: сохраняет или обновляет авторов, категории публикации из DTO в БД
 */
public class HabrSyncService {

    private static final Logger logger = LogManager.getLogger(HabrSyncService.class);

    private final SessionFactory sessionFactory;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final PublicationRepository publicationRepository;
    private final PublicationMapper publicationMapper;

    public HabrSyncService(SessionFactory sessionFactory,
                           AuthorRepository authorRepository,
                           CategoryRepository categoryRepository,
                           PublicationRepository publicationRepository,
                           PublicationMapper publicationMapper) {
        this.sessionFactory = sessionFactory;
        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
        this.publicationRepository = publicationRepository;
        this.publicationMapper = publicationMapper;
    }

    /**
     * Сохраняет или обновляет список статей
     * @param dtos список DTO статей
     */
    public void saveOrUpdateArticles(List<ParsedPublicationDto> dtos) {
        logger.info("Получено {} статей для синхронизации.", dtos.size());
        for (ParsedPublicationDto dto : dtos) {
            saveOrUpdateSingleArticle(dto);
        }
    }

    /**
     * Сохраняет или обновляет одну статью: автора, категории, публикацию
     * @param dto DTO статьи
     */
    private void saveOrUpdateSingleArticle(ParsedPublicationDto dto) {
        logger.debug("Начало обработки статьи: {}", dto.title());

        Session session = sessionFactory.getCurrentSession();
        Transaction transaction = null;

        try {
            transaction = session.beginTransaction();

            Author author = authorRepository.findByNickname(dto.author().nickname())
                    .map(existingAuthor -> {
                        logger.trace("Обновление существующего автора: {}", existingAuthor.getNickname());
                        publicationMapper.updateAuthorEntity(existingAuthor, dto.author());
                        return existingAuthor;
                    })
                    .orElseGet(() -> {
                        logger.debug("Создание нового автора: {}", dto.author().nickname());
                        Author newAuthor = publicationMapper.toAuthorEntity(dto.author());
                        return authorRepository.save(newAuthor);
                    });

            Set<Category> categories = new HashSet<>();
            for (ParsedPublicationDto.ParsedCategoryDto catDto : dto.categories()) {
                Category category = categoryRepository.findBySlug(catDto.slug())
                        .map(existingCategory -> {
                            logger.trace("Обновление существующей категории: {}", existingCategory.getSlug());
                            publicationMapper.updateCategoryEntity(existingCategory, catDto);
                            return existingCategory;
                        })
                        .orElseGet(() -> {
                            logger.debug("Создание новой категории: {}", catDto.slug());
                            Category newCategory = publicationMapper.toCategoryEntity(catDto);
                            return categoryRepository.save(newCategory);
                        });
                categories.add(category);
            }

            publicationRepository.findByFullTextUrl(dto.fullTextUrl())
                    .ifPresentOrElse(
                            existingPub -> {
                                logger.debug("Обновление существующей публикации: {}", dto.fullTextUrl());
                                publicationMapper.updatePublicationEntity(existingPub, dto, author, categories);
                            },
                            () -> {
                                logger.debug("Создание новой публикации: {}", dto.fullTextUrl());
                                Publication newPub = publicationMapper.toPublicationEntity(dto, author, categories);
                                publicationRepository.save(newPub);
                            }
                    );

            transaction.commit();
            logger.info("Статья успешно сохранена в БД: {}", dto.title());

        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
                logger.warn("Транзакция откачена из-за ошибки.");
            }

            logger.error("Ошибка при синхронизации статьи [{}]: {}", dto.fullTextUrl(), e.getMessage(), e);
        }
    }
}