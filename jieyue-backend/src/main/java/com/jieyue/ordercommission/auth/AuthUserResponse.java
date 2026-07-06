package com.jieyue.ordercommission.auth;

import java.util.List;

public record AuthUserResponse(
        String token,
        String username,
        String displayName,
        String role,
        String roleLabel,
        String salesGroup,
        List<MenuItem> menus
) {
}
