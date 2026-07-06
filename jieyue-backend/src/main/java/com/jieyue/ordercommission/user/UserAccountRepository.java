package com.jieyue.ordercommission.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByUsernameAndIdNot(String username, Long id);

    long countByRole(UserRole role);

    long countByRoleAndEnabledTrue(UserRole role);

    @Query("""
            SELECT u FROM UserAccount u
            WHERE (:username IS NULL OR :username = '' OR LOWER(u.username) LIKE LOWER(CONCAT('%', :username, '%')))
              AND (:displayName IS NULL OR :displayName = '' OR LOWER(u.displayName) LIKE LOWER(CONCAT('%', :displayName, '%')))
              AND (:salesGroup IS NULL OR :salesGroup = '' OR LOWER(u.salesGroup) LIKE LOWER(CONCAT('%', :salesGroup, '%')))
            ORDER BY u.id DESC
            """)
    Page<UserAccount> search(
            @Param("username") String username,
            @Param("displayName") String displayName,
            @Param("salesGroup") String salesGroup,
            Pageable pageable
    );
}
