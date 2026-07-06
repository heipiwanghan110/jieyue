package com.jieyue.ordercommission.auth;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthTokenRepository extends JpaRepository<AuthToken, String> {

    void deleteByUsername(String username);
}
