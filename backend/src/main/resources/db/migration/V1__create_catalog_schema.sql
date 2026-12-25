-- Phase 2: Catalog module schema for MySQL (InnoDB, utf8mb4)

CREATE TABLE domains (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    slug        VARCHAR(120) NOT NULL,
    description VARCHAR(500) NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT uk_domains_name UNIQUE (name),
    CONSTRAINT uk_domains_slug UNIQUE (slug),
    INDEX idx_domains_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE topics (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    domain_id   BIGINT       NOT NULL,
    parent_id   BIGINT       NULL,
    name        VARCHAR(120) NOT NULL,
    slug        VARCHAR(150) NOT NULL,
    description VARCHAR(500) NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT uk_topics_slug UNIQUE (slug),
    CONSTRAINT fk_topics_domain FOREIGN KEY (domain_id) REFERENCES domains (id) ON DELETE RESTRICT,
    CONSTRAINT fk_topics_parent FOREIGN KEY (parent_id) REFERENCES topics (id) ON DELETE RESTRICT,
    INDEX idx_topics_domain (domain_id),
    INDEX idx_topics_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE genres (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(80)  NOT NULL,
    slug        VARCHAR(100) NOT NULL,
    description VARCHAR(300) NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT uk_genres_name UNIQUE (name),
    CONSTRAINT uk_genres_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE learning_resources (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    domain_id         BIGINT       NOT NULL,
    resource_kind     VARCHAR(20)  NOT NULL,
    title             VARCHAR(255) NOT NULL,
    slug              VARCHAR(280) NOT NULL,
    summary           TEXT         NULL,
    author            VARCHAR(200) NULL,
    external_url      VARCHAR(500) NULL,
    language_code     VARCHAR(16)  NOT NULL DEFAULT 'en',
    difficulty        VARCHAR(20)  NOT NULL DEFAULT 'BEGINNER',
    estimated_minutes INT          NULL,
    publish_status    VARCHAR(20)  NOT NULL DEFAULT 'PUBLISHED',
    version           BIGINT       NOT NULL DEFAULT 0,
    created_at        DATETIME(6)  NOT NULL,
    updated_at        DATETIME(6)  NOT NULL,
    CONSTRAINT uk_learning_resources_slug UNIQUE (slug),
    CONSTRAINT fk_learning_resources_domain FOREIGN KEY (domain_id) REFERENCES domains (id) ON DELETE RESTRICT,
    INDEX idx_resources_domain_status (domain_id, publish_status),
    INDEX idx_resources_kind (resource_kind),
    INDEX idx_resources_difficulty (difficulty),
    INDEX idx_resources_title (title)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE books (
    resource_id  BIGINT       PRIMARY KEY,
    isbn         VARCHAR(32)  NULL,
    publisher    VARCHAR(150) NULL,
    publish_year INT          NULL,
    page_count   INT          NULL,
    edition      VARCHAR(50)  NULL,
    CONSTRAINT uk_books_isbn UNIQUE (isbn),
    CONSTRAINT fk_books_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE chapters (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    book_id        BIGINT       NOT NULL,
    chapter_number INT          NOT NULL,
    title          VARCHAR(255) NOT NULL,
    overview       TEXT         NULL,
    start_page     INT          NULL,
    end_page       INT          NULL,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    CONSTRAINT uk_chapters_book_number UNIQUE (book_id, chapter_number),
    CONSTRAINT fk_chapters_book FOREIGN KEY (book_id) REFERENCES books (resource_id) ON DELETE CASCADE,
    INDEX idx_chapters_book (book_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE resource_files (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    resource_id     BIGINT       NOT NULL,
    original_name   VARCHAR(255) NOT NULL,
    storage_key     VARCHAR(255) NOT NULL,
    mime_type       VARCHAR(100) NOT NULL,
    size_bytes      BIGINT       NOT NULL,
    attachment_kind VARCHAR(20)  NOT NULL,
    uploaded_at     DATETIME(6)  NOT NULL,
    CONSTRAINT uk_resource_files_storage_key UNIQUE (storage_key),
    CONSTRAINT fk_resource_files_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id) ON DELETE CASCADE,
    INDEX idx_resource_files_resource (resource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE resource_topics (
    resource_id BIGINT NOT NULL,
    topic_id    BIGINT NOT NULL,
    PRIMARY KEY (resource_id, topic_id),
    CONSTRAINT fk_resource_topics_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id) ON DELETE CASCADE,
    CONSTRAINT fk_resource_topics_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE resource_genres (
    resource_id BIGINT NOT NULL,
    genre_id    BIGINT NOT NULL,
    PRIMARY KEY (resource_id, genre_id),
    CONSTRAINT fk_resource_genres_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id) ON DELETE CASCADE,
    CONSTRAINT fk_resource_genres_genre FOREIGN KEY (genre_id) REFERENCES genres (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
