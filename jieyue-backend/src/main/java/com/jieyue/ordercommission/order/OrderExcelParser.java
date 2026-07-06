package com.jieyue.ordercommission.order;

import com.jieyue.ordercommission.common.ImportDateParser;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public final class OrderExcelParser {

    private static final DataFormatter FORMATTER = new DataFormatter();

    private OrderExcelParser() {
    }

    public static ParsedSheet parse(InputStream inputStream) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(inputStream)) {
            Sheet sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
            if (sheet == null) {
                throw new IllegalArgumentException("Excel文件没有工作表");
            }
            int headerRowIndex = findHeaderRowIndex(sheet);
            Row headerRow = sheet.getRow(headerRowIndex);
            if (headerRow == null) {
                throw new IllegalArgumentException("Excel文件缺少表头");
            }
            Map<String, Integer> headerIndex = new HashMap<>();
            for (Cell cell : headerRow) {
                String header = FORMATTER.formatCellValue(cell).trim();
                if (!header.isEmpty()) {
                    headerIndex.put(header, cell.getColumnIndex());
                }
            }
            return new ParsedSheet(sheet, headerIndex, headerRowIndex);
        }
    }

    public static String normalizeHeader(String header) {
        if (header == null) {
            return "";
        }
        return header.replace("\n", "").replace("\r", "").replace(" ", "").trim();
    }

    private static int findHeaderRowIndex(Sheet sheet) {
        int lastRow = sheet.getLastRowNum();
        for (int rowIndex = 0; rowIndex <= Math.min(50, lastRow); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null) {
                continue;
            }
            boolean hasOrderDate = false;
            boolean hasCustomerOrProduct = false;
            for (Cell cell : row) {
                String normalized = normalizeHeader(FORMATTER.formatCellValue(cell));
                if ("下单日期".equals(normalized)) {
                    hasOrderDate = true;
                }
                if ("客户".equals(normalized) || "商品ID".equals(normalized) || "SKU".equals(normalized)) {
                    hasCustomerOrProduct = true;
                }
            }
            if (hasOrderDate && hasCustomerOrProduct) {
                return rowIndex;
            }
        }
        return 0;
    }

    public static String getCellValue(Row row, Map<String, Integer> headerIndex, String header) {
        Integer index = headerIndex.get(header);
        if (index == null) {
            return "";
        }
        return getCellValue(row, index);
    }

    public static String getCellValue(Row row, int index) {
        Cell cell = row.getCell(index);
        if (cell == null) {
            return "";
        }
        return FORMATTER.formatCellValue(cell).trim();
    }

    public static String getMappedValue(Row row, Map<String, Integer> headerIndex, Map<String, String> fieldToHeader, String field) {
        String header = fieldToHeader.get(field);
        if (header == null) {
            return "";
        }
        return getCellValue(row, headerIndex, header);
    }

    public static LocalDate getMappedRequiredDate(
            Row row,
            Map<String, Integer> headerIndex,
            Map<String, String> fieldToHeader,
            String field,
            String fieldLabel
    ) {
        return ImportDateParser.parseRequiredCell(getMappedCell(row, headerIndex, fieldToHeader, field), fieldLabel);
    }

    public static LocalDate getMappedOptionalDate(
            Row row,
            Map<String, Integer> headerIndex,
            Map<String, String> fieldToHeader,
            String field,
            String fieldLabel
    ) {
        return ImportDateParser.parseOptionalCell(getMappedCell(row, headerIndex, fieldToHeader, field), fieldLabel);
    }

    public static LocalDate getRequiredDateCellValue(
            Row row,
            Map<String, Integer> headerIndex,
            String header,
            String fieldLabel
    ) {
        Integer index = headerIndex.get(header);
        if (index == null) {
            throw new IllegalArgumentException(fieldLabel + "不能为空");
        }
        return ImportDateParser.parseRequiredCell(row.getCell(index), fieldLabel);
    }

    private static Cell getMappedCell(
            Row row,
            Map<String, Integer> headerIndex,
            Map<String, String> fieldToHeader,
            String field
    ) {
        String header = fieldToHeader.get(field);
        if (header == null) {
            return null;
        }
        Integer index = headerIndex.get(header);
        if (index == null) {
            return null;
        }
        return row.getCell(index);
    }

    public record ParsedSheet(Sheet sheet, Map<String, Integer> headerIndex, int headerRowIndex) {
    }
}
