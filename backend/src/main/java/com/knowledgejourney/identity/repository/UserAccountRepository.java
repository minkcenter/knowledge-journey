package com.knowledgejourney.identity.repository;

import com.knowledgejourney.identity.entity.UserAccount;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    @EntityGraph(attributePaths = {"roles"})
    Optional<UserAccount> findWithRolesByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"roles"})
    Optional<UserAccount> findWithRolesById(Long id);

    boolean existsByEmailIgnoreCase(String email);
}
