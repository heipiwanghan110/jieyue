package com.jieyue.ordercommission.user;

import jakarta.validation.constraints.NotNull;

public record UserRequest(
        String username,
        String password,
        String displayName,
        @NotNull UserRole role,
        String assigneeName,
        String salesGroup
) {
}
