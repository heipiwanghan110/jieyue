package com.jieyue.ordercommission.order;

import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.common.PageRequestSupport;
import com.jieyue.ordercommission.common.PagedResponse;
import com.jieyue.ordercommission.user.UserAccount;
import com.jieyue.ordercommission.user.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class OperationLogService {

    private final OperationLogRepository operationLogRepository;
    private final CurrentUserService currentUserService;

    public OperationLogService(
            OperationLogRepository operationLogRepository,
            CurrentUserService currentUserService
    ) {
        this.operationLogRepository = operationLogRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public List<OperationLogResponse> listByEntity(String entityType, Long entityId) {
        return operationLogRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId).stream()
                .map(OperationLogResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OperationLogFilterOptions filterOptions() {
        requireAdmin();
        return OperationLogSupport.filterOptions();
    }

    @Transactional(readOnly = true)
    public PagedResponse<OperationLogResponse> list(
            String entityType,
            String operatorName,
            String action,
            int page,
            int size
    ) {
        requireAdmin();
        Page<OperationLog> result = operationLogRepository.search(
                normalize(entityType),
                normalize(operatorName),
                normalize(action),
                PageRequestSupport.of(page, size)
        );
        return PagedResponse.from(result.map(OperationLogResponse::from));
    }

    @Transactional
    public void logChange(
            UserAccount user,
            String entityType,
            Long entityId,
            String fieldName,
            String oldValue,
            String newValue
    ) {
        if (Objects.equals(oldValue, newValue)) {
            return;
        }
        operationLogRepository.save(new OperationLog(
                entityType,
                entityId,
                fieldName,
                truncate(oldValue),
                truncate(newValue),
                user.getDisplayName(),
                LocalDateTime.now()
        ));
    }

    @Transactional
    public void logCreate(UserAccount user, String entityType, Long entityId, String summary) {
        logChange(user, entityType, entityId, OperationLogSupport.ACTION_CREATE, null, summary);
    }

    @Transactional
    public void logImport(UserAccount user, String entityType, Long entityId, String summary) {
        logChange(user, entityType, entityId, OperationLogSupport.ACTION_IMPORT, null, summary);
    }

    private UserAccount requireAdmin() {
        UserAccount user = currentUserService.requireCurrentUser();
        if (user.getRole() != UserRole.ADMIN) {
            throw new OperationLogAccessDeniedException();
        }
        return user;
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() <= 512 ? value : value.substring(0, 512);
    }
}
