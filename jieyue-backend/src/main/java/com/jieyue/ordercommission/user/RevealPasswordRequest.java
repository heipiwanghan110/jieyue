package com.jieyue.ordercommission.user;

import jakarta.validation.constraints.NotBlank;

public record RevealPasswordRequest(
        @NotBlank String adminPassword
) {
}
