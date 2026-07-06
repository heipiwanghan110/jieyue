package com.jieyue.ordercommission.order;

import java.time.LocalDateTime;

public record OrderAttachmentResponse(
        Long id,
        Long orderLineId,
        String fileName,
        String contentType,
        long fileSize,
        String uploadedBy,
        LocalDateTime uploadedAt
) {
    public static OrderAttachmentResponse from(OrderAttachment attachment) {
        return new OrderAttachmentResponse(
                attachment.getId(),
                attachment.getOrderLineId(),
                attachment.getFileName(),
                attachment.getContentType(),
                attachment.getFileSize(),
                attachment.getUploadedBy(),
                attachment.getUploadedAt()
        );
    }
}
