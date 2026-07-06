package com.jieyue.ordercommission.sku;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class SkuExceptionHandler {

    @ExceptionHandler(SkuNotFoundException.class)
    ResponseEntity<Map<String, String>> handleNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", "SKU不存在"));
    }

    @ExceptionHandler(DuplicateSkuException.class)
    ResponseEntity<Map<String, String>> handleDuplicate() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "SKU已存在"));
    }
}
