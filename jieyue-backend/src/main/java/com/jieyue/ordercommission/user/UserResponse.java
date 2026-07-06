package com.jieyue.ordercommission.user;

public record UserResponse(
        Long id,
        String username,
        String displayName,
        UserRole role,
        String roleLabel,
        String assigneeName,
        String salesGroup,
        boolean passwordRevealable,
        boolean enabled,
        String enabledLabel
) {
    public static UserResponse from(UserAccount user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getRole(),
                user.getRole().getLabel(),
                user.getAssigneeName(),
                user.getSalesGroup(),
                user.isPasswordRevealable(),
                user.isEnabled(),
                user.isEnabled() ? "启用" : "禁用"
        );
    }
}
