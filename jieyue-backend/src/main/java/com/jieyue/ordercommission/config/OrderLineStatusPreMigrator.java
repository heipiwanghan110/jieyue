package com.jieyue.ordercommission.config;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * 在 Hibernate 收缩 status 列之前，将历史枚举值迁移为三态模型。
 */
@Component
@Profile("docker")
public class OrderLineStatusPreMigrator implements BeanPostProcessor {

    private final DataSource dataSource;
    private boolean migrated;

    public OrderLineStatusPreMigrator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        if (!migrated && "entityManagerFactory".equals(beanName)) {
            migrateStatusesWithSql();
            migrated = true;
        }
        return bean;
    }

    private void migrateStatusesWithSql() {
        try (Connection connection = dataSource.getConnection()) {
            if (!tableExists(connection, "order_lines")) {
                return;
            }
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("""
                        ALTER TABLE order_lines
                        MODIFY COLUMN status VARCHAR(32) NOT NULL
                        """);
                statement.executeUpdate("""
                        UPDATE order_lines
                        SET status = 'ORDERED'
                        WHERE status = 'PENDING_PURCHASE'
                        """);
                statement.executeUpdate("""
                        UPDATE order_lines
                        SET status = 'SHIPPED'
                        WHERE status IN ('DELIVERED', 'PENDING_INVOICE', 'INVOICED', 'SETTLED')
                        """);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to migrate order line statuses", exception);
        }
    }

    private static boolean tableExists(Connection connection, String tableName) throws SQLException {
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet tables = metadata.getTables(connection.getCatalog(), null, tableName, new String[]{"TABLE"})) {
            return tables.next();
        }
    }
}
