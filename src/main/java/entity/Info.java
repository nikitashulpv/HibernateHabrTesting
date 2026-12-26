package entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Objects;

/**
 * Сущность дополнительных данных публикации
 */
@Entity
@Table(name = "infos")
@Getter
@Setter
@NoArgsConstructor
public class Info {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "publication_id", nullable = false, unique = true)
    private Publication publication;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "image_url", length = 512)
    private String imageUrl;

    @Column(name = "full_text_url", length = 512)
    private String fullTextUrl;

    /**
     * Сравнение сущностей по первичному ключу
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Info that = (Info) o;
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