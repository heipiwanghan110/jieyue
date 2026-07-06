package com.jieyue.ordercommission.order;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OperationLogSupportTest {

    @Test
    void formatValueTranslatesCommonEnglishValues() {
        assertThat(OperationLogSupport.formatValue("status", "ORDERED")).isEqualTo("已订货");
        assertThat(OperationLogSupport.formatValue("status", "SHIPPED")).isEqualTo("已发货");
        assertThat(OperationLogSupport.formatValue("role", "ADMIN")).isEqualTo("管理员");
        assertThat(OperationLogSupport.formatValue("enabled", "true")).isEqualTo("是");
        assertThat(OperationLogSupport.formatValue("enabled", "false")).isEqualTo("否");
        assertThat(OperationLogSupport.formatValue("source", "manual")).isEqualTo("手工录入");
        assertThat(OperationLogSupport.formatValue("source", "import")).isEqualTo("导入");
        assertThat(OperationLogSupport.formatValue("deleted", "true")).isEqualTo("已删除");
    }

    @Test
    void formatValueKeepsChineseTextUntouched() {
        assertThat(OperationLogSupport.formatValue("productName", "过滤减压阀")).isEqualTo("过滤减压阀");
        assertThat(OperationLogSupport.formatValue("CREATE", "日志测试客户 (LOG-001)"))
                .isEqualTo("日志测试客户 (LOG-001)");
    }

    @Test
    void actionLabelTranslatesFieldNames() {
        assertThat(OperationLogSupport.actionLabel("deleted")).isEqualTo("删除");
        assertThat(OperationLogSupport.actionLabel("status")).isEqualTo("状态");
        assertThat(OperationLogSupport.actionLabel("CREATE")).isEqualTo("新增");
    }
}
