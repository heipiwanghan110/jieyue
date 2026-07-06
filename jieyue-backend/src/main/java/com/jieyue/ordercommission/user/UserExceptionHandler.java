package com.jieyue.ordercommission.user;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class UserExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    ResponseEntity<Map<String, String>> handleNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", "用户不存在"));
    }

    @ExceptionHandler(DuplicateUsernameException.class)
    ResponseEntity<Map<String, String>> handleDuplicateUsername() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "登录账号已存在"));
    }

    @ExceptionHandler(UserAccessDeniedException.class)
    ResponseEntity<Map<String, String>> handleAccessDenied() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", "仅管理员可管理用户"));
    }

    @ExceptionHandler(LastAdminException.class)
    ResponseEntity<Map<String, String>> handleLastAdmin() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "系统至少保留一名管理员"));
    }

    @ExceptionHandler(InvalidUserRequestException.class)
    ResponseEntity<Map<String, String>> handleInvalidRequest(InvalidUserRequestException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidAdminPasswordException.class)
    ResponseEntity<Map<String, String>> handleInvalidAdminPassword() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "管理员密码错误"));
    }

    @ExceptionHandler(PasswordNotRevealableException.class)
    ResponseEntity<Map<String, String>> handlePasswordNotRevealable() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "该用户密码不可查看"));
    }

    @ExceptionHandler(CannotDisableSelfException.class)
    ResponseEntity<Map<String, String>> handleCannotDisableSelf() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "不能禁用当前登录账号"));
    }
}
