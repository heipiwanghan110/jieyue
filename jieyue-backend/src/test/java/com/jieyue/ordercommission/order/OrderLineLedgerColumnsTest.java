package com.jieyue.ordercommission.order;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OrderLineLedgerColumnsTest {

    @Test
    void importHeadersMatchCurrentImportTemplate() {
        assertThat(OrderLineLedgerColumns.IMPORT_HEADERS).containsExactly(
                "下单日期", "开票日期", "采购组", "客户", "客户订购部门", "客户订购人", "客户采购",
                "PO编号1", "PO编号2", "PO编号3", "客户料号Code", "商品ID", "订单数量",
                "销售未税单价", "销售负责人", "现况", "成本未税单价", "供应商"
        );
    }

    @Test
    void templateHeadersMatchLatestLedgerLayout() {
        assertThat(OrderLineLedgerColumns.TEMPLATE_HEADERS).containsExactly(
                "下单日期", "开票日期", "采购组", "客户",
                "客户订购部门", "客户订购人", "客户采购", "PO编号1", "PO编号2", "PO编号3",
                "客户料号", "商品ID", "客户描述", "商品名称", "商品型号",
                "品牌", "订单数量", "单位", "销售未税单价", "销售未税总价", "销售含税单价", "销售含税总价",
                "销售负责人", "现况", "成本未税单价", "成本未税总价", "成本含税单价", "成本含税总价",
                "附件", "备注", "供应商", "供应商联系人", "供应商联系方式",
                "提成人员", "未税毛利润率", "未税毛利润", "含税毛利润"
        );
    }

    @Test
    void importHeadersMapToImportFields() {
        Map<String, Integer> headerIndex = new LinkedHashMap<>();
        for (int i = 0; i < OrderLineLedgerColumns.IMPORT_HEADERS.size(); i++) {
            headerIndex.put(OrderLineLedgerColumns.IMPORT_HEADERS.get(i), i);
        }

        assertThat(OrderLineLedgerColumns.buildImportFieldMapping(headerIndex))
                .containsEntry("orderDate", "下单日期")
                .containsEntry("invoiceDate", "开票日期")
                .containsEntry("salesGroup", "采购组")
                .containsEntry("customer", "客户")
                .containsEntry("customerOrderDept", "客户订购部门")
                .containsEntry("customerOrderContact", "客户订购人")
                .containsEntry("customerPurchaser", "客户采购")
                .containsEntry("poNo1", "PO编号1")
                .containsEntry("poNo2", "PO编号2")
                .containsEntry("poNo3", "PO编号3")
                .containsEntry("customerPartNo", "客户料号Code")
                .containsEntry("productId", "商品ID")
                .containsEntry("quantity", "订单数量")
                .containsEntry("salesPrice", "销售未税单价")
                .containsEntry("assignee", "销售负责人")
                .containsEntry("status", "现况")
                .containsEntry("costPrice", "成本未税单价")
                .containsEntry("supplier", "供应商");
    }
}
