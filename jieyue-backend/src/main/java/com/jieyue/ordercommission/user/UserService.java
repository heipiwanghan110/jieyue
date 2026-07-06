package com.jieyue.ordercommission.user;

import com.jieyue.ordercommission.auth.AuthService;
import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.common.PageRequestSupport;
import com.jieyue.ordercommission.common.PagedResponse;
import com.jieyue.ordercommission.order.OperationLogService;
import com.jieyue.ordercommission.order.OperationLogSupport;
import com.jieyue.ordercommission.security.ReversiblePasswordCipher;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserAccountRepository userAccountRepository;
    private final CurrentUserService currentUserService;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final ReversiblePasswordCipher passwordCipher;
    private final OperationLogService operationLogService;

    public UserService(
            UserAccountRepository userAccountRepository,
            CurrentUserService currentUserService,
            PasswordEncoder passwordEncoder,
            AuthService authService,
            ReversiblePasswordCipher passwordCipher,
            OperationLogService operationLogService
    ) {
        this.userAccountRepository = userAccountRepository;
        this.currentUserService = currentUserService;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.passwordCipher = passwordCipher;
        this.operationLogService = operationLogService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserResponse> list(String username, String displayName, String salesGroup, int page, int size) {
        requireAdmin();
        Page<UserAccount> result = userAccountRepository.search(
                username,
                displayName,
                salesGroup,
                PageRequestSupport.of(page, size)
        );
        return PagedResponse.from(result.map(UserResponse::from));
    }

    @Transactional
    public UserResponse create(UserRequest request) {
        requireAdmin();
        validateCreateRequest(request);

        if (userAccountRepository.existsByUsername(request.username().trim())) {
            throw new DuplicateUsernameException();
        }

        String plainPassword = request.password().trim();
        UserAccount user = new UserAccount(
                request.username().trim(),
                passwordEncoder.encode(plainPassword),
                resolveDisplayName(request),
                request.role(),
                normalize(request.assigneeName()),
                normalize(request.salesGroup())
        );
        user.updatePasswordCredentials(user.getPasswordHash(), passwordCipher.encrypt(plainPassword));
        user = userAccountRepository.save(user);
        UserAccount admin = requireAdmin();
        operationLogService.logCreate(
                admin,
                OperationLogSupport.ENTITY_USER,
                user.getId(),
                user.getDisplayName() + " (" + user.getUsername() + ")"
        );
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse update(Long id, UserRequest request) {
        requireAdmin();
        UserAccount user = userAccountRepository.findById(id)
                .orElseThrow(UserNotFoundException::new);

        validateUpdateRequest(request);
        ensureAdminRemains(user, request.role());

        UserAccount admin = requireAdmin();
        logIfChanged(admin, user.getId(), "displayName", user.getDisplayName(), resolveDisplayName(request));
        logIfChanged(admin, user.getId(), "role", user.getRole().name(), request.role().name());

        String assigneeName = request.assigneeName() == null
                ? user.getAssigneeName()
                : normalize(request.assigneeName());
        user.updateProfile(
                resolveDisplayName(request),
                request.role(),
                assigneeName,
                normalize(request.salesGroup())
        );

        if (request.password() != null && !request.password().isBlank()) {
            String plainPassword = request.password().trim();
            user.updatePasswordCredentials(
                    passwordEncoder.encode(plainPassword),
                    passwordCipher.encrypt(plainPassword)
            );
            authService.invalidateTokensForUser(user.getUsername());
            operationLogService.logChange(
                    admin,
                    OperationLogSupport.ENTITY_USER,
                    user.getId(),
                    "password",
                    null,
                    "已重置密码"
            );
        }

        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateStatus(Long id, boolean enabled) {
        UserAccount currentUser = requireAdmin();
        UserAccount user = userAccountRepository.findById(id)
                .orElseThrow(UserNotFoundException::new);

        if (!enabled && user.getId().equals(currentUser.getId())) {
            throw new CannotDisableSelfException();
        }
        if (!enabled && user.getRole() == UserRole.ADMIN && user.isEnabled()
                && userAccountRepository.countByRoleAndEnabledTrue(UserRole.ADMIN) <= 1) {
            throw new LastAdminException();
        }

        user.setEnabled(enabled);
        if (!enabled) {
            authService.invalidateTokensForUser(user.getUsername());
        }
        operationLogService.logChange(
                currentUser,
                OperationLogSupport.ENTITY_USER,
                user.getId(),
                "enabled",
                String.valueOf(!enabled),
                String.valueOf(enabled)
        );
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public RevealPasswordResponse revealPassword(Long id, String adminPassword) {
        UserAccount currentUser = requireAdmin();
        if (!passwordEncoder.matches(adminPassword, currentUser.getPasswordHash())) {
            throw new InvalidAdminPasswordException();
        }

        UserAccount user = userAccountRepository.findById(id)
                .orElseThrow(UserNotFoundException::new);
        if (!user.isPasswordRevealable()) {
            throw new PasswordNotRevealableException();
        }

        operationLogService.logChange(
                currentUser,
                OperationLogSupport.ENTITY_USER,
                user.getId(),
                OperationLogSupport.ACTION_UPDATE,
                null,
                "查看用户密码"
        );

        return new RevealPasswordResponse(passwordCipher.decrypt(user.getPasswordCipher()));
    }

    private void logIfChanged(UserAccount admin, Long id, String field, String oldValue, String newValue) {
        operationLogService.logChange(admin, OperationLogSupport.ENTITY_USER, id, field, oldValue, newValue);
    }

    private UserAccount requireAdmin() {
        UserAccount currentUser = currentUserService.requireCurrentUser();
        if (currentUser.getRole() != UserRole.ADMIN) {
            throw new UserAccessDeniedException();
        }
        return currentUser;
    }

    private void validateCreateRequest(UserRequest request) {
        if (request.username() == null || request.username().isBlank()) {
            throw new InvalidUserRequestException("登录账号为必填项");
        }
        if (request.password() == null || request.password().isBlank()) {
            throw new InvalidUserRequestException("密码为必填项");
        }
        validateRoleFields(request);
    }

    private void validateUpdateRequest(UserRequest request) {
        validateRoleFields(request);
    }

    private void validateRoleFields(UserRequest request) {
        if (request.role() == UserRole.ADMIN) {
            return;
        }
        if (request.salesGroup() == null || request.salesGroup().isBlank()) {
            throw new InvalidUserRequestException("所属销售组为必填项");
        }
        if (request.displayName() == null || request.displayName().isBlank()) {
            throw new InvalidUserRequestException("显示名称为必填项");
        }
    }

    private String resolveDisplayName(UserRequest request) {
        if (request.displayName() != null && !request.displayName().isBlank()) {
            return request.displayName().trim();
        }
        if (request.role() == UserRole.ADMIN && request.username() != null && !request.username().isBlank()) {
            return request.username().trim();
        }
        throw new InvalidUserRequestException("显示名称为必填项");
    }

    private void ensureAdminRemains(UserAccount user, UserRole nextRole) {
        if (user.getRole() == UserRole.ADMIN && nextRole != UserRole.ADMIN
                && user.isEnabled()
                && userAccountRepository.countByRoleAndEnabledTrue(UserRole.ADMIN) <= 1) {
            throw new LastAdminException();
        }
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
