package com.jieyue.ordercommission.export;

import com.jieyue.ordercommission.commission.CommissionReportResponse;
import com.jieyue.ordercommission.commission.CommissionReportRowResponse;
import com.jieyue.ordercommission.commission.CommissionService;
import com.jieyue.ordercommission.order.OrderLineLedgerColumns;
import com.jieyue.ordercommission.order.OrderLineResponse;
import com.jieyue.ordercommission.order.OrderLineStatus;
import com.jieyue.ordercommission.order.OrderService;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExportService {

    private static final List<String> SENSITIVE_HEADERS = List.of(
            "成本未税单价", "成本未税总价", "成本含税单价", "成本含税总价",
            "提成人员", "提成金额",
            "未税毛利润率", "未税毛利润", "含税毛利润"
    );

    private final OrderService orderService;
    private final CommissionService commissionService;

    public ExportService(
            OrderService orderService,
            CommissionService commissionService
    ) {
        this.orderService = orderService;
        this.commissionService = commissionService;
    }

    public byte[] exportOrderLines(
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
        List<OrderLineResponse> lines = orderService.listLinesForExport(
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
        );
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("订单行台账");
            boolean showSensitiveColumns = lines.stream().anyMatch(OrderLineResponse::showSensitiveFields);
            List<String> columns = new ArrayList<>(OrderLineLedgerColumns.TEMPLATE_HEADERS);
            if (!showSensitiveColumns) {
                columns.removeIf(SENSITIVE_HEADERS::contains);
            }

            Row header = sheet.createRow(0);
            for (int i = 0; i < columns.size(); i++) {
                header.createCell(i).setCellValue(columns.get(i));
            }

            int rowIndex = 1;
            for (OrderLineResponse line : lines) {
                Row row = sheet.createRow(rowIndex++);
                for (int col = 0; col < columns.size(); col++) {
                    Object value = exportValue(columns.get(col), line);
                    writeCell(row, col, value);
                }
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private Object exportValue(String header, OrderLineResponse line) {
        return switch (header) {
            case "下单日期" -> text(line.orderDate());
            case "开票日期" -> text(line.invoiceDate());
            case "是否已完成开票" -> text(line.invoiceCompletionStatus());
            case "开票金额" -> number(line.invoicedSalesAmount());
            case "开票数量" -> number(line.invoicedQuantity());
            case "提成金额" -> text(line.commissionAmountText());
            case "采购组" -> text(line.salesGroup());
            case "客户" -> text(line.customerName());
            case "客户订购部门" -> text(line.customerOrderDept());
            case "客户订购人" -> text(line.customerOrderContact());
            case "客户采购" -> text(line.customerPurchaser());
            case "PO编号1" -> text(line.poNo1());
            case "PO编号2" -> text(line.poNo2());
            case "PO编号3" -> text(line.poNo3());
            case "客户料号" -> text(line.customerPartNo());
            case "商品ID" -> text(line.productId());
            case "客户描述" -> text(line.customerDescription());
            case "商品名称" -> text(line.productName());
            case "商品型号" -> text(line.model());
            case "品牌" -> text(line.brand());
            case "订单数量" -> number(line.quantity());
            case "单位" -> text(line.unit());
            case "销售未税单价" -> number(line.salesPrice());
            case "销售未税总价" -> number(line.salesAmount());
            case "销售含税单价" -> number(line.salesPriceInTax());
            case "销售含税总价" -> number(line.salesAmountInTax());
            case "销售负责人" -> text(line.assignee());
            case "现况" -> text(line.statusLabel());
            case "成本未税单价" -> number(line.costPrice());
            case "成本未税总价" -> number(line.costAmount());
            case "成本含税单价" -> number(line.costPriceInTax());
            case "成本含税总价" -> number(line.costAmountInTax());
            case "附件" -> text(line.attachmentNote());
            case "备注" -> text(line.remarks());
            case "供应商" -> text(line.supplierName());
            case "供应商联系人" -> text(line.supplierContact());
            case "供应商联系方式" -> text(line.supplierContactInfo());
            case "提成人员" -> commissionRates(line);
            case "未税毛利润率" -> number(line.grossProfitRate());
            case "未税毛利润" -> number(line.grossProfit());
            case "含税毛利润" -> number(line.grossProfitInTax());
            default -> "";
        };
    }

    private String commissionRates(OrderLineResponse line) {
        if (line.commissionRates() == null || line.commissionRates().isEmpty()) {
            return "";
        }
        return line.commissionRates().stream()
                .map(rate -> text(rate.beneficiary()) + " " + percent(rate.rate()))
                .toList()
                .stream()
                .reduce((left, right) -> left + "；" + right)
                .orElse("");
    }

    private String percent(BigDecimal value) {
        if (value == null) {
            return "";
        }
        return value.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private Double number(BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }

    private void writeCell(Row row, int col, Object value) {
        if (value == null) {
            row.createCell(col).setBlank();
            return;
        }
        if (value instanceof Number number) {
            row.createCell(col).setCellValue(number.doubleValue());
            return;
        }
        row.createCell(col).setCellValue(String.valueOf(value));
    }

    public byte[] exportCommissionReport(String month, String monthFrom, String monthTo) throws IOException {
        CommissionReportResponse report = commissionService.queryReport(month, monthFrom, monthTo);
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("提成明细");
            Row header = sheet.createRow(0);
            String[] columns = {"担当", "订单销售组", "订单数量", "订单金额", "已开票金额", "提成金额"};
            for (int i = 0; i < columns.length; i++) {
                header.createCell(i).setCellValue(columns[i]);
            }
            int rowIndex = 1;
            for (CommissionReportRowResponse detail : report.details()) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(detail.assignee() != null ? detail.assignee() : "");
                row.createCell(1).setCellValue(detail.salesGroup() != null ? detail.salesGroup() : "");
                row.createCell(2).setCellValue(detail.orderCount());
                row.createCell(3).setCellValue(detail.orderAmount().doubleValue());
                row.createCell(4).setCellValue(detail.invoicedAmount().doubleValue());
                row.createCell(5).setCellValue(detail.commissionAmount().doubleValue());
            }
            Row summary = sheet.createRow(rowIndex + 1);
            summary.createCell(0).setCellValue("下单月份");
            summary.createCell(1).setCellValue(report.orderMonth());
            summary.createCell(4).setCellValue(report.totalInvoicedAmount().doubleValue());
            summary.createCell(5).setCellValue(report.totalCommission().doubleValue());
            workbook.write(out);
            return out.toByteArray();
        }
    }
}
