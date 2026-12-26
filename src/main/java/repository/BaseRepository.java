package repository;

import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.util.List;
import java.util.Optional;

/**
 * Базовый абстрактный репозиторий с общими CRUD-операциями
 * @param <T>  тип сущности
 * @param <ID> тип первичного ключа
 */
public abstract class BaseRepository<T, ID> {

    protected final SessionFactory sessionFactory;
    private final Class<T> entityClass;

    protected BaseRepository(SessionFactory sessionFactory, Class<T> entityClass) {
        this.sessionFactory = sessionFactory;
        this.entityClass = entityClass;
    }

    /** Возвращает текущую сессию Hibernate */
    protected Session getSession() {
        return sessionFactory.getCurrentSession();
    }

    /**
     * Сохраняет новую сущность
     * @param entity сущность
     * @return та же сущность
     */
    public T save(T entity) {
        getSession().persist(entity);
        return entity;
    }

    /**
     * Обновляет сущность
     * @param entity сущность
     * @return managed-копия сущности
     */
    public T update(T entity) {
        return getSession().merge(entity);
    }

    /**
     * Ищет сущность по первичному ключу.
     * @param id идентификатор
     * @return Optional с сущностью
     */
    public Optional<T> findById(ID id) {
        return Optional.ofNullable(getSession().find(entityClass, id));
    }

    /**
     * Возвращает все сущности данного типа
     * @return список сущностей
     */
    public List<T> findAll() {
        return getSession().createQuery("FROM " +
                        entityClass.getSimpleName(), entityClass)
                .getResultList();
    }

    /**
     * Удаляет сущность
     * @param entity сущность
     */
    public void delete(T entity) {
        Session session = getSession();
        session.remove(session.contains(entity) ? entity :
                session.merge(entity));
    }
}