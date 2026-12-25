package com.knowledgejourney.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Objects;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "books")
public class Book {

    @Id
    @Column(name = "resource_id")
    private Long resourceId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "resource_id")
    private LearningResource resource;

    @Column(unique = true, length = 32)
    private String isbn;

    @Column(length = 150)
    private String publisher;

    @Column(name = "publish_year")
    private Integer publishYear;

    @Column(name = "page_count")
    private Integer pageCount;

    @Column(length = 50)
    private String edition;

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Book that)) return false;
        return resourceId != null && Objects.equals(resourceId, that.resourceId);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
