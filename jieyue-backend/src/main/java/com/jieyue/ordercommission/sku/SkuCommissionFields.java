package com.jieyue.ordercommission.sku;

import java.math.BigDecimal;
import java.util.List;

public final class SkuCommissionFields {

    public static final int MAX_RATES = 10;

    public static final String LABEL_A = "销售提成A";
    public static final String LABEL_B = "销售提成B";
    public static final String LABEL_C = "销售提成C";
    public static final String LABEL_D = "销售提成D";
    public static final String LABEL_E = "销售提成E";

    public static final List<String> LABELS = List.of(
            LABEL_A, LABEL_B, LABEL_C, LABEL_D, LABEL_E
    );

    private SkuCommissionFields() {
    }

    public static BigDecimal rateFrom(List<SkuCommissionRate> rates, String label) {
        return rates.stream()
                .filter(rate -> label.equals(rate.getBeneficiary()))
                .map(SkuCommissionRate::getRate)
                .findFirst()
                .orElse(null);
    }

    public static void validate(BigDecimal... rates) {
        for (BigDecimal rate : rates) {
            if (rate != null && rate.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("提成比例不能为负数");
            }
            if (rate != null && rate.compareTo(BigDecimal.ONE) > 0) {
                throw new IllegalArgumentException("提成比例不能大于100%");
            }
        }
    }

    public static String[] importTemplateHeaders() {
        java.util.ArrayList<String> headers = new java.util.ArrayList<>(java.util.List.of(
                "客户料号Code", "商品ID", "客户描述", "商品名称", "商品型号", "品牌", "单位"
        ));
        for (int i = 1; i <= MAX_RATES; i++) {
            headers.add("提成人员" + i);
            headers.add("提成比例" + i);
        }
        return headers.toArray(String[]::new);
    }

    public static int[] importCommissionRateColumnIndexes() {
        int[] columns = new int[MAX_RATES];
        for (int i = 0; i < MAX_RATES; i++) {
            columns[i] = 8 + i * 2;
        }
        return columns;
    }
}
