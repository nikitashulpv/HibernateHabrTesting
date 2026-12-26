package repository;

import entity.Category;
import org.hibernate.SessionFactory;

import java.util.List;
import java.util.Optional;

/**
 * Репозиторий для работы с сущностью Category
 * Наследует стандартные CRUD-операции из BaseRepository
 */
public class CategoryRepository extends BaseRepository<Category, Long> {

    public CategoryRepository(SessionFactory sessionFactory) {
        super(sessionFactory, Category.class);
    }

    /**
     * Ищет категорию по slug
     * @param slug уникальный идентификатор категории
     * @return Optional с найденной категорией
     */
    public Optional<Category> findBySlug(String slug) {
        return getSession().createQuery(
                        "SELECT c FROM Category c " +
                                "WHERE c.slug = :slug",
                        Category.class)
                .setParameter("slug", slug)
                .uniqueResultOptional();
    }

    /**
     * Возвращает все категории с загруженными публикациями
     * DISTINCT убирает дубликаты из-за JOIN по коллекции
     * @return список категорий с публикациями
     */
    public List<Category> findAllWithDetails() {
        return getSession().createQuery(
                        "SELECT DISTINCT c FROM Category c " +
                                "LEFT JOIN FETCH c.publications",
                        Category.class)
                .getResultList();
    }
}