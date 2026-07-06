package com.jieyue.ordercommission.importbatch;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportErrorTextsTest {

    @Test
    void truncatesLongMessages() {
        String longText = "x".repeat(600);
        assertEquals(512, ImportErrorTexts.messageFrom(new IllegalArgumentException(longText)).length());
    }

    @Test
    void mapsDataTooLongColumnToReadableMessage() {
        String message = ImportErrorTexts.messageFrom(new IllegalArgumentException(
                "Data too long for column 'remarks' at row 1"
        ));
        assertEquals("字段「remarks」内容过长，请缩短后重试", message);
    }

    @Test
    void mapsImportErrorMessageColumnToReadableMessage() {
        String message = ImportErrorTexts.messageFrom(new IllegalArgumentException(
                "Data too long for column 'message' at row 1"
        ));
        assertTrue(message.contains("导入错误说明过长"));
    }
}
