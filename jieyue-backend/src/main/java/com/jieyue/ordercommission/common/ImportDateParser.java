package com.jieyue.ordercommission.common;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public final class ImportDateParser {

    private static final DataFormatter FORMATTER = new DataFormatter();

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("yyyy/M/d"),
            DateTimeFormatter.ofPattern("yyyy-M-d"),
            DateTimeFormatter.ofPattern("yyyy.M.d"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy/M/dd"),
            DateTimeFormatter.ofPattern("yyyy/MM/d")
    );

    private static final List<DateTimeFormatter> DATE_TIME_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy/M/d H:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/M/d HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd H:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/M/d H:mm"),
            DateTimeFormatter.ofPattern("yyyy/M/d HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-M-d H:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-M-d HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd H:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-M-d H:mm"),
            DateTimeFormatter.ofPattern("yyyy-M-d HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd H:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    );

    private ImportDateParser() {
    }

    public static LocalDate parseRequiredCell(Cell cell, String fieldLabel) {
        LocalDate date = parseOptionalCell(cell, fieldLabel);
        if (date == null) {
            throw new IllegalArgumentException(fieldLabel + "不能为空");
        }
        return date;
    }

    public static LocalDate parseOptionalCell(Cell cell, String fieldLabel) {
        if (cell == null) {
            return null;
        }
        LocalDateTime excelDateTime = readExcelDateTimeCell(cell);
        if (excelDateTime != null) {
            return excelDateTime.toLocalDate();
        }
        String text = FORMATTER.formatCellValue(cell).trim();
        if (text.isEmpty()) {
            return null;
        }
        return parse(text, fieldLabel);
    }

    public static LocalDateTime parseOptionalDateTimeCell(Cell cell, String fieldLabel) {
        if (cell == null) {
            return null;
        }
        LocalDateTime excelDateTime = readExcelDateTimeCell(cell);
        if (excelDateTime != null) {
            return excelDateTime;
        }
        String text = FORMATTER.formatCellValue(cell).trim();
        if (text.isEmpty()) {
            return null;
        }
        return parseDateTime(text, fieldLabel);
    }

    public static LocalDate parseRequired(String text, String fieldLabel) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(fieldLabel + "不能为空");
        }
        return parse(text, fieldLabel);
    }

    public static LocalDate parseOptional(String text, String fieldLabel) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return parse(text, fieldLabel);
    }

    public static LocalDate parse(String text, String fieldLabel) {
        String normalized = normalizeDate(text);
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(normalized, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        for (DateTimeFormatter formatter : DATE_TIME_FORMATTERS) {
            try {
                return LocalDateTime.parse(normalizeDateTime(text), formatter).toLocalDate();
            } catch (DateTimeParseException ignored) {
            }
        }
        throw new IllegalArgumentException(fieldLabel + "格式无效: " + text);
    }

    public static LocalDateTime parseDateTime(String text, String fieldLabel) {
        String normalized = normalizeDateTime(text);
        for (DateTimeFormatter formatter : DATE_TIME_FORMATTERS) {
            try {
                return LocalDateTime.parse(normalized, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(normalized, formatter).atStartOfDay();
            } catch (DateTimeParseException ignored) {
            }
        }
        throw new IllegalArgumentException(fieldLabel + "格式无效: " + text);
    }

    private static LocalDateTime readExcelDateTimeCell(Cell cell) {
        if (cell.getCellType() != CellType.NUMERIC) {
            return null;
        }
        if (!DateUtil.isCellDateFormatted(cell) && !DateUtil.isValidExcelDate(cell.getNumericCellValue())) {
            return null;
        }
        return DateUtil.getLocalDateTime(cell.getNumericCellValue());
    }

    private static String normalizeDate(String text) {
        String value = normalizeDateTime(text);
        int space = value.indexOf(' ');
        if (space > 0) {
            value = value.substring(0, space).trim();
        }
        int tab = value.indexOf('\t');
        if (tab > 0) {
            value = value.substring(0, tab).trim();
        }
        return value;
    }

    private static String normalizeDateTime(String text) {
        return text.trim()
                .replace('／', '/')
                .replace('－', '-')
                .replace('—', '-')
                .replace('T', ' ');
    }
}
