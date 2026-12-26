package entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Сущность автора публикаций
 * Связана с Publication отношением один ко многим
 */
@Entity
@Table(name = "authors")
@Getter
@Setter
@NoArgsConstructor
public class Author {
    @OneToMany(mappedBy = "author", cascade = CascadeType.ALL,
            orphanRemoval = true)
    private List<Publication> publications = new ArrayList<>();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nickname", length = 64, nullable = false)
    private String nickname;

    @Column(name = "name", length = 128, nullable = false)
    private String name;

    @Column(name = "rating", precision = 3, scale = 2)
    private BigDecimal rating;

    @Column(name = "followers_count")
    private Integer followersCount;

    /**
     * Добавляет публикацию к автору и синхронизирует обратную сторону связи
     * @param publication публикация
     */
    public void addPublication(Publication publication) {
        this.publications.add(publication);
        publication.setAuthor(this);
    }

    /**
     * Удаляет публикацию из списка автора и разрывает обратную сторону связи
     * @param publication публикация
     */
    public void removePublication(Publication publication) {
        this.publications.remove(publication);
        publication.setAuthor(null);
    }

    /**
     * Сравнение сущностей по первичному ключу
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Author that = (Author) o;
        return id != null && Objects.equals(id, that.id);
    }

    /**
     * Хэш по id для сохранённых сущностей, иначе по классу
     */
    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : getClass().hashCode();
    }
}