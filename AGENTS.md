# AGENTS.md – Knowledge Journey

## 1. Project Context
This project is Knowledge Journey, a multi-domain self-learning platform.

The application provides:
- Knowledge Library.
- Learning Path Management.
- Reading Progress.
- Bookmarks and Notes.
- User Authentication and Authorization.

Refer to the documentation in `/docs` before making architectural changes.

## 2. Technology Stack
Backend:
- Java
- Spring Boot
- Spring Web MVC
- Spring Data JPA
- Hibernate
- Spring Security
- JWT
- MySQL
- Maven

Frontend:
- React
- JavaScript
- Vite

## 3. Architecture Rules
- Use Modular Monolith architecture.
- Follow Separation of Concerns.
- Follow layered architecture: Controller, Service, Repository.
- Each module must have clear responsibilities.
- Do not let Controllers directly access Repositories.
- Do not access another module's internal Repository directly.
- Avoid unnecessary abstractions and overengineering.

## 4. RESTful API Rules
- Use appropriate HTTP methods.
- Use meaningful resource-based URLs.
- Use correct HTTP status codes.
- Support pagination, sorting, and filtering where appropriate.
- Use DTOs for requests and responses.
- Never expose JPA Entities directly through API responses.

## 5. JPA and Hibernate Rules
- Use Spring Data JPA.
- Define primary keys and relationships explicitly.
- Avoid unnecessary bidirectional relationships.
- Avoid FetchType.EAGER unless justified.
- Prevent N+1 query problems.
- Use transactions appropriately.
- Avoid unnecessary CascadeType.ALL.
- Do not use Lombok @Data on JPA Entities.

## 6. Security Rules
- Use Spring Security and JWT.
- Hash passwords using BCrypt or an appropriate PasswordEncoder.
- Never store plaintext passwords.
- Never hardcode credentials or JWT secrets.
- Validate resource ownership.
- Never allow users to access other users' private data.
- Do not allow public registration to assign ADMIN roles.

## 7. Code Quality
- Follow Java naming conventions.
- Keep Controllers thin.
- Put business logic in Services.
- Use DTOs and validation.
- Implement centralized exception handling.
- Write readable, maintainable, testable code.
- Follow SOLID principles when appropriate.
- Do not introduce unnecessary dependencies.

## 8. Database Rules
- Use MySQL.
- Maintain database integrity with PK, FK, UNIQUE and appropriate constraints.
- Manage schema changes through SQL migration files or Flyway when configured.
- Never modify or delete existing data without checking the impact.
- Do not assume the database schema matches the Entity classes without verification.

## 9. Working Rules
Before implementing a feature:
1. Inspect the existing code.
2. Understand the current architecture.
3. Explain the proposed implementation.
4. Identify affected modules and database tables.
5. Implement incrementally.
6. Test the implementation.
7. Report changed files and potential issues.

Do not rewrite existing code unnecessarily.

Do not implement multiple unrelated features in one operation.

Do not make architectural changes without explaining the reason and impact.

When uncertain about an existing design decision, inspect the project and ask before making destructive changes.

## 10. Documentation
Keep project documentation updated when changing:
- Architecture.
- Database schema.
- API contracts.
- Security design.
- Development roadmap.