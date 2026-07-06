package com.jieyue.ordercommission.export;

import com.jieyue.ordercommission.noorderdelivery.NoOrderDeliveryResponse;
import com.jieyue.ordercommission.noorderdelivery.NoOrderDeliveryService;
import com.jieyue.ordercommission.order.OrderLineResponse;
import com.jieyue.ordercommission.order.OrderLineStatus;
import com.jieyue.ordercommission.order.OrderService;
import com.jieyue.ordercommission.salesgroupinfo.SalesGroupInfoRepository;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class DeliveryNoteService {

    private static final String JY_TEMPLATE = "templates/delivery/JY送货单模板.xlsx";
    private static final int FIRST_DETAIL_ROW_INDEX = 8;
    private static final int TEMPLATE_DETAIL_ROWS = 4;

    private final OrderService orderService;
    private final NoOrderDeliveryService noOrderDeliveryService;
    private final SalesGroupInfoRepository salesGroupInfoRepository;

    public DeliveryNoteService(
            OrderService orderService,
            NoOrderDeliveryService noOrderDeliveryService,
            SalesGroupInfoRepository salesGroupInfoRepository
    ) {
        this.orderService = orderService;
        this.noOrderDeliveryService = noOrderDeliveryService;
        this.salesGroupInfoRepository = salesGroupInfoRepository;
    }

    public byte[] buildDeliveryNote(
            Long customerId,
            String orderNo,
            String productId,
            String productName,
            String model,
            String brand,
            OrderLineStatus status,
            LocalDate orderDateFrom,
            LocalDate orderDateTo,
            LocalDate invoiceDateFrom,
            LocalDate invoiceDateTo,
            String invoiceCompletionStatus,
            String advancedConditions,
            List<Long> ids
    ) throws IOException {
        List<DeliveryNoteLine> lines = orderService.listLinesForExport(
                        customerId,
                        orderNo,
                        productId,
                        productName,
                        model,
                        brand,
                        status,
                        orderDateFrom,
                        orderDateTo,
                        invoiceDateFrom,
                        invoiceDateTo,
                        invoiceCompletionStatus,
                        advancedConditions,
                        ids
                ).stream()
                .map(DeliveryNoteLine::fromOrderLine)
                .toList();
        return buildValidatedJyDeliveryNote(lines, "没有可打印的订单行数据");
    }

    public byte[] buildNoOrderDeliveryNote(
            Long customerId,
            String productId,
            String status,
            List<Long> ids
    ) throws IOException {
        List<DeliveryNoteLine> lines = noOrderDeliveryService.listForDeliveryNote(
                        customerId,
                        productId,
                        status,
                        ids
                ).stream()
                .map(DeliveryNoteLine::fromNoOrderDelivery)
                .toList();
        return buildValidatedJyDeliveryNote(lines, "没有可打印的无订单送货记录");
    }

    private byte[] buildValidatedJyDeliveryNote(List<DeliveryNoteLine> lines, String emptyMessage) throws IOException {
        if (lines.isEmpty()) {
            throw new IllegalArgumentException(emptyMessage);
        }
        String salesGroup = validateSingleSalesGroup(lines);
        if (!"JY".equalsIgnoreCase(salesGroup)) {
            throw new IllegalArgumentException("暂不支持该采购组送货单模板：" + salesGroup);
        }
        return buildJyDeliveryNote(lines, salesGroup);
    }

    private String validateSingleSalesGroup(List<DeliveryNoteLine> lines) {
        Set<String> groups = new LinkedHashSet<>();
        for (DeliveryNoteLine line : lines) {
            String group = normalize(line.salesGroup());
            if (group.isEmpty()) {
                throw new IllegalArgumentException("记录缺少采购组，无法打印送货单");
            }
            groups.add(group);
        }
        if (groups.size() > 1) {
            throw new IllegalArgumentException("选择的数据采购组不同，不允许打印送货单");
        }
        return groups.iterator().next();
    }

    private byte[] buildJyDeliveryNote(List<DeliveryNoteLine> lines, String salesGroup) throws IOException {
        String warehouseContact = resolveWarehouseContact(salesGroup);
        ClassPathResource resource = new ClassPathResource(JY_TEMPLATE);
        try (
                InputStream input = resource.getInputStream();
                Workbook workbook = new XSSFWorkbook(input);
                ByteArrayOutputStream output = new ByteArrayOutputStream()
        ) {
            Sheet sheet = workbook.getSheetAt(0);
            ensureDetailRows(sheet, lines.size());
            fillHeader(sheet, lines, warehouseContact);
            fillDetails(sheet, lines);
            workbook.write(output);
            return output.toByteArray();
        }
    }

    private void fillHeader(Sheet sheet, List<DeliveryNoteLine> lines, String warehouseContact) {
        DeliveryNoteLine first = lines.get(0);
        setText(sheet, 4, 1, "客户：" + text(first.customerName()));
        setText(sheet, 4, 6, "");
        setText(sheet, 4, 7, "");
        setText(sheet, 5, 1, "联系人：" + text(first.customerContactPerson()));
        setText(sheet, 6, 1, "地址：" + text(first.customerContactAddress()));
        setText(sheet, 6, 7, LocalDate.now().toString());
        setText(sheet, 14, 2, warehouseContact);
    }

    private String resolveWarehouseContact(String salesGroup) {
        return salesGroupInfoRepository.findByCompanyShortName(salesGroup)
                .map(info -> normalize(info.getWarehouseContact()))
                .orElse("");
    }

    private void fillDetails(Sheet sheet, List<DeliveryNoteLine> lines) {
        for (int i = 0; i < Math.max(lines.size(), TEMPLATE_DETAIL_ROWS); i++) {
            Row row = sheet.getRow(FIRST_DETAIL_ROW_INDEX + i);
            if (row == null) {
                row = sheet.createRow(FIRST_DETAIL_ROW_INDEX + i);
            }
            if (i >= lines.size()) {
                clearDetailRow(row);
                continue;
            }
            DeliveryNoteLine line = lines.get(i);
            setCell(row, 1, String.valueOf(i + 1));
            setCell(row, 2, text(line.productName()));
            setCell(row, 3, text(line.model()));
            setCell(row, 4, text(line.brand()));
            setCell(row, 5, line.quantity());
            setCell(row, 6, text(line.unit()));
            setCell(row, 7, "");
        }
    }

    private void ensureDetailRows(Sheet sheet, int lineCount) {
        int extraRows = Math.max(0, lineCount - TEMPLATE_DETAIL_ROWS);
        if (extraRows <= 0) {
            return;
        }
        int insertAt = FIRST_DETAIL_ROW_INDEX + TEMPLATE_DETAIL_ROWS;
        sheet.shiftRows(insertAt, sheet.getLastRowNum(), extraRows, true, false);
        Row templateRow = sheet.getRow(FIRST_DETAIL_ROW_INDEX + TEMPLATE_DETAIL_ROWS - 1);
        for (int i = 0; i < extraRows; i++) {
            Row target = sheet.createRow(insertAt + i);
            copyRowStyle(templateRow, target);
        }
    }

    private void copyRowStyle(Row source, Row target) {
        target.setHeight(source.getHeight());
        for (int col = 0; col < source.getLastCellNum(); col++) {
            Cell sourceCell = source.getCell(col);
            if (sourceCell == null) {
                continue;
            }
            Cell targetCell = target.createCell(col);
            CellStyle style = sourceCell.getCellStyle();
            if (style != null) {
                targetCell.setCellStyle(style);
            }
        }
    }

    private void clearDetailRow(Row row) {
        for (int col = 1; col <= 7; col++) {
            setCell(row, col, "");
        }
    }

    private void setText(Sheet sheet, int rowIndex, int colIndex, String value) {
        Row row = sheet.getRow(rowIndex);
        if (row == null) {
            row = sheet.createRow(rowIndex);
        }
        setCell(row, colIndex, value);
    }

    private void setCell(Row row, int colIndex, Object value) {
        Cell cell = row.getCell(colIndex);
        CellStyle style = cell == null ? null : cell.getCellStyle();
        if (cell != null) {
            row.removeCell(cell);
        }
        cell = row.createCell(colIndex);
        if (style != null) {
            cell.setCellStyle(style);
        }
        if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
            return;
        }
        cell.setCellValue(text(value));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private String text(Object value) {
        return Objects.toString(value, "");
    }

    private record DeliveryNoteLine(
            String salesGroup,
            String customerName,
            String customerContactPerson,
            String customerContactAddress,
            String productName,
            String model,
            String brand,
            Object quantity,
            String unit
    ) {
        static DeliveryNoteLine fromOrderLine(OrderLineResponse line) {
            return new DeliveryNoteLine(
                    line.salesGroup(),
                    line.customerName(),
                    line.customerContactPerson(),
                    line.customerContactAddress(),
                    line.productName(),
                    line.model(),
                    line.brand(),
                    line.quantity(),
                    line.unit()
            );
        }

        static DeliveryNoteLine fromNoOrderDelivery(NoOrderDeliveryResponse record) {
            return new DeliveryNoteLine(
                    record.salesGroup(),
                    record.customerName(),
                    record.customerOrderContact(),
                    "",
                    record.productName(),
                    record.model(),
                    record.brand(),
                    record.quantity(),
                    record.unit()
            );
        }
    }
}
