package entity;

import entity.Publication;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Сущность категории публикаций
 * Связана с Publication отношением многие ко многим через таблицу publication_categories
 */
@Entity
@Table(name = "categories")
@Getter
@Setter
@NoArgsConstructor
public class Category {
    @ManyToMany(mappedBy = "categories")
    private Set<Publication> publications = new HashSet<>();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "slug", length = 128, nullable = false)
    private String slug;

    @Column(name = "title", length = 128, nullable = false)
    private String title;

    /**
     * Сравнение сущностей по первичному ключу
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Category that = (Category) o;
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