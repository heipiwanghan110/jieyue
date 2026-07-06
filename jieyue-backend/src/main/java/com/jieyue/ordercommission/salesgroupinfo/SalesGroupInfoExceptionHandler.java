package com.jieyue.ordercommission.salesgroupinfo;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class SalesGroupInfoExceptionHandler {

    @ExceptionHandler(SalesGroupInfoNotFoundException.class)
    ResponseEntity<Map<String, String>> handleNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", "销售组信息不存在"));
    }

    @ExceptionHandler(DuplicateCompanyShortNameException.class)
    ResponseEntity<Map<String, String>> handleDuplicate() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "公司简称已存在"));
    }
}
