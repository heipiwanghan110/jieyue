package com.jieyue.ordercommission.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "order_attachments")
public class OrderAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long orderLineId;

    @Column(nullable = false, length = 256)
    private String fileName;

    @Column(length = 128)
    private String contentType;

    @Column(nullable = false)
    private long fileSize;

    @Column(nullable = false, length = 512)
    private String storagePath;

    @Column(nullable = false, length = 64)
    private String uploadedBy;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;

    protected OrderAttachment() {
    }

    public OrderAttachment(
            Long orderLineId,
            String fileName,
            String contentType,
            long fileSize,
            String storagePath,
            String uploadedBy,
            LocalDateTime uploadedAt
    ) {
        this.orderLineId = orderLineId;
        this.fileName = fileName;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.storagePath = storagePath;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = uploadedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getOrderLineId() {
        return orderLineId;
    }

    public String getFileName() {
        return fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getFileSize() {
        return fileSize;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public String getUploadedBy() {
        return uploadedBy;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }
}
