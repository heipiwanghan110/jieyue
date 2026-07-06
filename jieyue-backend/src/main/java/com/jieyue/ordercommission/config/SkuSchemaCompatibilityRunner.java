package com.jieyue.ordercommission.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SkuSchemaCompatibilityRunner implements ApplicationRunner {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public SkuSchemaCompatibilityRunner(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!hasSkuCustomerIdColumn()) {
            return;
        }
        String productName;
        try (Connection connection = dataSource.getConnection()) {
            productName = connection.getMetaData().getDatabaseProductName().toLowerCase();
        }
        if (productName.contains("mysql")) {
            jdbcTemplate.execute("ALTER TABLE skus MODIFY COLUMN customer_id BIGINT NULL");
        } else if (productName.contains("h2")) {
            jdbcTemplate.execute("ALTER TABLE skus ALTER COLUMN customer_id BIGINT NULL");
        }
    }

    private boolean hasSkuCustomerIdColumn() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            return hasColumn(metaData, "skus", "customer_id")
                    || hasColumn(metaData, "SKUS", "CUSTOMER_ID");
        }
    }

    private boolean hasColumn(DatabaseMetaData metaData, String tableName, String columnName) throws Exception {
        try (ResultSet columns = metaData.getColumns(null, null, tableName, columnName)) {
            return columns.next();
        }
    }
}
