package com.jieyue.ordercommission.auth;

import com.jieyue.ordercommission.user.UserAccount;
import com.jieyue.ordercommission.user.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final AuthTokenRepository authTokenRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserAccountRepository userAccountRepository,
            AuthTokenRepository authTokenRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userAccountRepository = userAccountRepository;
        this.authTokenRepository = authTokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public AuthUserResponse login(LoginRequest request) {
        UserAccount user = userAccountRepository.findByUsername(request.username())
                .orElseThrow(InvalidCredentialsException::new);

        if (!user.isEnabled()) {
            throw new UserDisabledException();
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        String token = UUID.randomUUID().toString();
        authTokenRepository.save(new AuthToken(token, user.getUsername(), LocalDateTime.now()));
        return toResponse(user, token);
    }

    public Optional<UserAccount> resolveUserByToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return authTokenRepository.findById(token)
                .map(AuthToken::getUsername)
                .flatMap(userAccountRepository::findByUsername)
                .filter(UserAccount::isEnabled);
    }

    public AuthUserResponse currentUser(UserAccount user) {
        return toResponse(user, null);
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            authTokenRepository.deleteById(token);
        }
    }

    public void invalidateTokensForUser(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        authTokenRepository.deleteByUsername(username);
    }

    private AuthUserResponse toResponse(UserAccount user, String token) {
        return new AuthUserResponse(
                token,
                user.getUsername(),
                user.getDisplayName(),
                user.getRole().name(),
                user.getRole().getLabel(),
                user.getSalesGroup(),
                MenuItem.forRole(user.getRole())
        );
    }
}
