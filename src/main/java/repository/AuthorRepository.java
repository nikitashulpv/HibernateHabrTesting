package repository;

import entity.Author;
import org.hibernate.SessionFactory;

import java.util.List;
import java.util.Optional;

/**
 * Репозиторий для работы с сущностью Author
 * Наследует CRUD-операции из BaseRepository
 */
public class AuthorRepository extends BaseRepository<Author, Long> {

    public AuthorRepository(SessionFactory sessionFactory) {
        super(sessionFactory, Author.class);
    }

    /**
     * Ищет автора по никнейму
     * @param nickname ник автора
     * @return Optional с найденным автором
     */
    public Optional<Author> findByNickname(String nickname) {
        return getSession().createQuery(
                        "SELECT a FROM Author a " +
                                "WHERE a.nickname = :nickname",
                        Author.class)
                .setParameter("nickname", nickname)
                .uniqueResultOptional();
    }

    /**
     * Возвращает всех авторов с загруженными публикациями
     * Использует DISTINCT, чтобы избежать дубликатов
     * @return список авторов с публикациями
     */
    public List<Author> findAllWithDetails() {
        return getSession().createQuery(
                        "SELECT DISTINCT a FROM Author a " +
                                "LEFT JOIN FETCH a.publications",
                        Author.class)
                .getResultList();
    }
}