package com.jieyue.ordercommission.auth;

import com.jieyue.ordercommission.user.UserAccount;
import com.jieyue.ordercommission.user.UserRole;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    public UserAccount requireCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserAccount user)) {
            throw new IllegalStateException("未登录或登录已失效");
        }
        return user;
    }

    public DataScope resolveDataScope(UserAccount user) {
        if (user.getRole() == UserRole.ADMIN) {
            return DataScope.all();
        }
        String salesGroup = user.getSalesGroup();
        if (salesGroup == null || salesGroup.isBlank()) {
            return DataScope.forSalesGroup(DataScope.NO_SALES_GROUP);
        }
        return DataScope.forSalesGroup(salesGroup.trim());
    }

    public record DataScope(String assignee, String salesGroup, boolean unrestricted) {
        public static final String NO_SALES_GROUP = "__NO_SALES_GROUP__";

        public static DataScope all() {
            return new DataScope(null, null, true);
        }

        public static DataScope forSalesGroup(String salesGroup) {
            return new DataScope(null, salesGroup, false);
        }
    }
}
