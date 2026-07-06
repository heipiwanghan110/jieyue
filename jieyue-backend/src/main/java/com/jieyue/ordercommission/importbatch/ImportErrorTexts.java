package com.jieyue.ordercommission.importbatch;

public final class ImportErrorTexts {

    public static final int MAX_FIELD_LENGTH = 64;
    public static final int MAX_VALUE_LENGTH = 512;
    public static final int MAX_MESSAGE_LENGTH = 512;

    private ImportErrorTexts() {
    }

    public static String messageFrom(Exception ex) {
        return truncate(resolveMessage(ex), MAX_MESSAGE_LENGTH);
    }

    public static String fieldFrom(String field) {
        return truncate(field, MAX_FIELD_LENGTH);
    }

    public static String rawValueFrom(String rawValue) {
        return truncate(rawValue, MAX_VALUE_LENGTH);
    }

    private static String resolveMessage(Exception ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return ex.getClass().getSimpleName();
        }
        if (message.contains("Data too long for column")) {
            String column = message.replaceAll(".*column '([^']+)'.*", "$1");
            if ("message".equals(column)) {
                return "导入错误说明过长，系统未能完整记录，请缩短 Excel 中过长的文本后重试";
            }
            return "字段「" + column + "」内容过长，请缩短后重试";
        }
        int newline = message.indexOf('\n');
        if (newline > 0) {
            return message.substring(0, newline).trim();
        }
        return message.trim();
    }

    public static String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
