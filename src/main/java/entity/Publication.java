package entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Сущность публикации
 * @ManyToOne с Author
 * @ManyToMany с Category
 */
@Entity
@Table(name = "publications")
@Getter
@Setter
@NoArgsConstructor
public class Publication {
    @OneToOne(mappedBy = "publication", cascade = CascadeType.ALL,
            orphanRemoval = true)
    private Info info;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private Author author;

    @ManyToMany
    @JoinTable(
            name = "publication_categories",
            joinColumns = @JoinColumn(name = "publication_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private Set<Category> categories = new HashSet<>();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", length = 255, nullable = false)
    private String title;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "reading_time")
    private Integer readingTime;

    @Column(name = "views_count")
    private Integer viewsCount;

    @Column(name = "preview_text", columnDefinition = "TEXT")
    private String previewText;

    /**
     * Добавляет категорию и синхронизирует обратную сторону связи
     * @param category категория
     */
    public void addCategory(Category category) {
        this.categories.add(category);
        category.getPublications().add(this);
    }

    /**
     * Удаляет категорию и синхронизирует обратную сторону связи
     * @param category категория
     */
    public void removeCategory(Category category) {
        this.categories.remove(category);
        category.getPublications().remove(this);
    }

    /**
     * Сравнение сущностей по первичному ключу
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Publication that = (Publication) o;
        return id != null && Objects.equals(id, that.id);
    }

    /**
     * Хэш по id для сохранённых сущностей, иначе по классу.
     */
    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : getClass().hashCode();
    }
}