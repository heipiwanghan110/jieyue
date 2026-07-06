package com.jieyue.ordercommission.common;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ImportDateParserTest {

    @Test
    void parsesSlashDateWithSingleDigitMonthAndDay() {
        assertEquals(LocalDate.of(2026, 5, 28), ImportDateParser.parse("2026/5/28", "下单日期"));
        assertEquals(LocalDate.of(2026, 5, 28), ImportDateParser.parse("2026/05/28", "下单日期"));
    }

    @Test
    void parsesDashDateWithSingleDigitMonthAndDay() {
        assertEquals(LocalDate.of(2026, 5, 28), ImportDateParser.parse("2026-5-28", "下单日期"));
    }

    @Test
    void parsesDateTimeTextByTakingDatePart() {
        assertEquals(LocalDate.of(2026, 5, 28), ImportDateParser.parse("2026/5/28 0:00:00", "下单日期"));
    }

    @Test
    void parsesExcelDateCell() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            var sheet = workbook.createSheet();
            var row = sheet.createRow(0);
            Cell cell = row.createCell(0);
            cell.setCellValue(LocalDate.of(2026, 5, 28));

            assertEquals(LocalDate.of(2026, 5, 28), ImportDateParser.parseOptionalCell(cell, "下单日期"));
        }
    }

    @Test
    void optionalCellReturnsNullForBlankCell() {
        assertNull(ImportDateParser.parseOptionalCell(null, "下单日期"));
    }

    @Test
    void rejectsInvalidDateFormat() {
        assertThrows(IllegalArgumentException.class, () -> ImportDateParser.parse("28/5/2026", "下单日期"));
    }
}
