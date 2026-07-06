package com.jieyue.ordercommission.invoiceinfo;

import java.util.ArrayList;
import java.util.List;

public final class InvoiceInfoColumns {

    public static final List<String> IMPORT_HEADERS = List.of(
            "订单号",
            "商品ID",
            "商品名称",
            "品牌",
            "商品型号",
            "订单数量",
            "单位",
            "销售未税单价",
            "销售含税单价",
            "销售未税总价",
            "销售含税总价",
            "开票日"
    );

    public static final List<String> EXPORT_HEADERS = buildExportHeaders();

    /** @deprecated use {@link #IMPORT_HEADERS} */
    @Deprecated
    public static final List<String> TEMPLATE_HEADERS = IMPORT_HEADERS;

    private InvoiceInfoColumns() {
    }

    private static List<String> buildExportHeaders() {
        List<String> headers = new ArrayList<>(IMPORT_HEADERS);
        headers.add("状态");
        headers.add("创建日期");
        headers.add("操作日期");
        return List.copyOf(headers);
    }
}
