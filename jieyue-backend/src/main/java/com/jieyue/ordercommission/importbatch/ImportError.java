package com.jieyue.ordercommission.importbatch;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "import_errors")
public class ImportError {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long batchId;

    @Column(nullable = false)
    private int rowNum;

    @Column(length = 64)
    private String field;

    @Column(length = 512)
    private String rawValue;

    @Column(nullable = false, length = 512)
    private String message;

    protected ImportError() {
    }

    public ImportError(Long batchId, int rowNum, String field, String rawValue, String message) {
        this.batchId = batchId;
        this.rowNum = rowNum;
        this.field = field;
        this.rawValue = rawValue;
        this.message = message;
    }

    public Long getId() {
        return id;
    }

    public Long getBatchId() {
        return batchId;
    }

    public int getRowNum() {
        return rowNum;
    }

    public String getField() {
        return field;
    }

    public String getRawValue() {
        return rawValue;
    }

    public String getMessage() {
        return message;
    }
}
