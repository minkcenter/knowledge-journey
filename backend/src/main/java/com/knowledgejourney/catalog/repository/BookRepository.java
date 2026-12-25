package com.knowledgejourney.catalog.repository;

import com.knowledgejourney.catalog.entity.Book;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {
    boolean existsByIsbn(String isbn);
    boolean existsByIsbnAndResourceIdNot(String isbn, Long resourceId);
    List<Book> findByResourceIdIn(Collection<Long> resourceIds);
}
