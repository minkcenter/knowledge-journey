-- Optional illustrative seed data for the public Catalog library (no user credentials).

INSERT INTO domains (name, slug, description, active, created_at, updated_at) VALUES
('Software Engineering', 'software-engineering', 'Backend architecture, relational databases, API design, and software testing.', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
('Economics', 'economics', 'Core macroeconomic concepts, markets, incentives, and personal financial planning.', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
('Languages', 'languages', 'Structured approaches for vocabulary retention, grammar, and fluency.', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
('Design', 'design', 'Layout grids, typography, visual contrast, and usability basics.', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));

INSERT INTO topics (domain_id, parent_id, name, slug, description, created_at, updated_at)
SELECT id, NULL, 'Backend Systems', 'backend-systems', 'HTTP services, persistence layers, and maintainable modular structure.', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM domains WHERE slug = 'software-engineering';

INSERT INTO topics (domain_id, parent_id, name, slug, description, created_at, updated_at)
SELECT d.id, t.id, 'Relational Databases', 'relational-databases', 'Schema normalization, constraints, indexing, and SQL queries.', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM domains d JOIN topics t ON t.slug = 'backend-systems'
WHERE d.slug = 'software-engineering';

INSERT INTO topics (domain_id, parent_id, name, slug, description, created_at, updated_at)
SELECT id, NULL, 'Budgeting & Saving', 'budgeting-saving', 'Cash-flow habits, emergency reserves, and compound growth basics.', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM domains WHERE slug = 'economics';

INSERT INTO topics (domain_id, parent_id, name, slug, description, created_at, updated_at)
SELECT id, NULL, 'Memory Techniques', 'memory-techniques', 'Active recall and spaced repetition schedules for durable study.', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM domains WHERE slug = 'languages';

INSERT INTO genres (name, slug, description, created_at, updated_at) VALUES
('Workbook', 'workbook', 'Hands-on exercises and structured practice guides.', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
('Reference', 'reference', 'Concise lookup material covering core rules and patterns.', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
('Introductory Guide', 'introductory-guide', 'Beginner-friendly explanation of foundational ideas.', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));

INSERT INTO learning_resources
    (domain_id, resource_kind, title, slug, summary, author, external_url, language_code, difficulty, estimated_minutes, publish_status, version, created_at, updated_at)
SELECT id, 'BOOK', 'Foundations of Relational Modeling', 'foundations-of-relational-modeling',
       'Practical introduction to tables, keys, normalization forms, and query performance.',
       'Knowledge Journey Editorial', NULL, 'en', 'BEGINNER', 360, 'PUBLISHED', 0, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM domains WHERE slug = 'software-engineering';

INSERT INTO learning_resources
    (domain_id, resource_kind, title, slug, summary, author, external_url, language_code, difficulty, estimated_minutes, publish_status, version, created_at, updated_at)
SELECT id, 'ARTICLE', 'REST API Design Checklist', 'rest-api-design-checklist',
       'Concise checklist covering resource naming, HTTP status codes, filtering, and pagination.',
       'Knowledge Journey Editorial', NULL, 'en', 'INTERMEDIATE', 45, 'PUBLISHED', 0, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM domains WHERE slug = 'software-engineering';

INSERT INTO learning_resources
    (domain_id, resource_kind, title, slug, summary, author, external_url, language_code, difficulty, estimated_minutes, publish_status, version, created_at, updated_at)
SELECT id, 'COURSE', 'Personal Cash-Flow Essentials', 'personal-cash-flow-essentials',
       'Module series walking through monthly tracking, saving targets, and risk awareness.',
       'Knowledge Journey Editorial', NULL, 'en', 'BEGINNER', 180, 'PUBLISHED', 0, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM domains WHERE slug = 'economics';

INSERT INTO learning_resources
    (domain_id, resource_kind, title, slug, summary, author, external_url, language_code, difficulty, estimated_minutes, publish_status, version, created_at, updated_at)
SELECT id, 'VIDEO', 'Spaced Repetition Study Routine', 'spaced-repetition-study-routine',
       'Short walkthrough showing how to schedule review intervals for new vocabulary.',
       'Knowledge Journey Editorial', NULL, 'en', 'BEGINNER', 25, 'PUBLISHED', 0, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM domains WHERE slug = 'languages';

INSERT INTO books (resource_id, isbn, publisher, publish_year, page_count, edition)
SELECT id, '978-0-000000-01-1', 'Knowledge Journey Press', 2026, 220, '1st'
FROM learning_resources WHERE slug = 'foundations-of-relational-modeling';

INSERT INTO chapters (book_id, chapter_number, title, overview, start_page, end_page, created_at, updated_at)
SELECT id, 1, 'Entities, Attributes, and Keys', 'Identifying domain nouns, primary keys, and natural vs surrogate identifiers.', 1, 42, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM learning_resources WHERE slug = 'foundations-of-relational-modeling';

INSERT INTO chapters (book_id, chapter_number, title, overview, start_page, end_page, created_at, updated_at)
SELECT id, 2, 'Relationships and Constraints', 'Modeling one-to-one, one-to-many, and many-to-many associations safely.', 43, 98, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM learning_resources WHERE slug = 'foundations-of-relational-modeling';

INSERT INTO resource_topics (resource_id, topic_id)
SELECT r.id, t.id FROM learning_resources r JOIN topics t ON t.slug = 'relational-databases'
WHERE r.slug = 'foundations-of-relational-modeling';

INSERT INTO resource_topics (resource_id, topic_id)
SELECT r.id, t.id FROM learning_resources r JOIN topics t ON t.slug = 'backend-systems'
WHERE r.slug = 'rest-api-design-checklist';

INSERT INTO resource_topics (resource_id, topic_id)
SELECT r.id, t.id FROM learning_resources r JOIN topics t ON t.slug = 'budgeting-saving'
WHERE r.slug = 'personal-cash-flow-essentials';

INSERT INTO resource_topics (resource_id, topic_id)
SELECT r.id, t.id FROM learning_resources r JOIN topics t ON t.slug = 'memory-techniques'
WHERE r.slug = 'spaced-repetition-study-routine';

INSERT INTO resource_genres (resource_id, genre_id)
SELECT r.id, g.id FROM learning_resources r JOIN genres g ON g.slug = 'introductory-guide'
WHERE r.slug IN ('foundations-of-relational-modeling', 'personal-cash-flow-essentials');

INSERT INTO resource_genres (resource_id, genre_id)
SELECT r.id, g.id FROM learning_resources r JOIN genres g ON g.slug = 'reference'
WHERE r.slug = 'rest-api-design-checklist';

INSERT INTO resource_genres (resource_id, genre_id)
SELECT r.id, g.id FROM learning_resources r JOIN genres g ON g.slug = 'workbook'
WHERE r.slug = 'spaced-repetition-study-routine';
