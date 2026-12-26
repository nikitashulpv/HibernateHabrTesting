package repository;

import entity.Publication;
import org.hibernate.SessionFactory;

import java.util.List;
import java.util.Optional;

/**
 * Репозиторий для работы с сущностью Publication
 * Наследует стандартные CRUD-операции из BaseRepository
 */
public class PublicationRepository extends BaseRepository<Publication, Long> {

    public PublicationRepository(SessionFactory sessionFactory) {
        super(sessionFactory, Publication.class);
    }

    /**
     * Ищет публикацию по URL полного текста
     * @param url URL полной статьи
     * @return Optional с найденной публикацией
     */
    public Optional<Publication> findByFullTextUrl(String url) {
        return getSession().createQuery(
                        "SELECT p FROM Publication p JOIN FETCH p.info " +
                                "WHERE p.info.fullTextUrl = :url",
                        Publication.class)
                .setParameter("url", url)
                .uniqueResultOptional();
    }

    /**
     * Возвращает все публикации с загруженными автором, Info и категориями
     * @return список публикаций с деталями
     */
    public List<Publication> findAllWithDetails() {
        return getSession().createQuery(
                        "SELECT DISTINCT p FROM Publication p " +
                                "LEFT JOIN FETCH p.author " +
                                "LEFT JOIN FETCH p.info " +
                                "LEFT JOIN FETCH p.categories",
                        Publication.class)
                .getResultList();
    }
}