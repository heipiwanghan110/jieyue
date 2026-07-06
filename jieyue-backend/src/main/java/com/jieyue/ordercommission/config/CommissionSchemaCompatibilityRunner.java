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

public class CommissionSchemaCompatibilityRunner implements ApplicationRunner {



    private final DataSource dataSource;

    private final JdbcTemplate jdbcTemplate;



    public CommissionSchemaCompatibilityRunner(DataSource dataSource, JdbcTemplate jdbcTemplate) {

        this.dataSource = dataSource;

        this.jdbcTemplate = jdbcTemplate;

    }



    @Override

    public void run(ApplicationArguments args) throws Exception {

        if (!hasCommissionDetailsTable()) {

            return;

        }

        String productName;

        try (Connection connection = dataSource.getConnection()) {

            productName = connection.getMetaData().getDatabaseProductName().toLowerCase();

        }

        if (hasCommissionRateColumn()) {

            if (productName.contains("mysql")) {

                jdbcTemplate.execute("ALTER TABLE commission_details MODIFY COLUMN commission_rate DECIMAL(8,4) NULL");

            } else if (productName.contains("h2")) {

                jdbcTemplate.execute("ALTER TABLE commission_details ALTER COLUMN commission_rate DECIMAL(8,4) NULL");

            }

        }

        if (!hasBaseCommissionAmountColumn()) {

            if (productName.contains("mysql")) {

                jdbcTemplate.execute(

                        "ALTER TABLE commission_details ADD COLUMN base_commission_amount DECIMAL(18,4) NOT NULL DEFAULT 0"

                );

            } else if (productName.contains("h2")) {

                jdbcTemplate.execute(

                        "ALTER TABLE commission_details ADD COLUMN base_commission_amount DECIMAL(18,4) NOT NULL DEFAULT 0"

                );

            }

        }

        jdbcTemplate.update(

                "UPDATE commission_details SET base_commission_amount = commission_amount "

                        + "WHERE base_commission_amount IS NULL OR base_commission_amount = 0"

        );

        if (!hasSalesGroupColumn()) {

            if (productName.contains("mysql")) {

                jdbcTemplate.execute(

                        "ALTER TABLE commission_details ADD COLUMN sales_group VARCHAR(64) NULL"

                );

            } else if (productName.contains("h2")) {

                jdbcTemplate.execute(

                        "ALTER TABLE commission_details ADD COLUMN sales_group VARCHAR(64) NULL"

                );

            }

        }

    }



    private boolean hasCommissionDetailsTable() throws Exception {

        try (Connection connection = dataSource.getConnection()) {

            DatabaseMetaData metaData = connection.getMetaData();

            return hasColumn(metaData, "commission_details", "commission_amount")

                    || hasColumn(metaData, "COMMISSION_DETAILS", "COMMISSION_AMOUNT");

        }

    }



    private boolean hasCommissionRateColumn() throws Exception {

        try (Connection connection = dataSource.getConnection()) {

            DatabaseMetaData metaData = connection.getMetaData();

            return hasColumn(metaData, "commission_details", "commission_rate")

                    || hasColumn(metaData, "COMMISSION_DETAILS", "COMMISSION_RATE");

        }

    }



    private boolean hasBaseCommissionAmountColumn() throws Exception {

        try (Connection connection = dataSource.getConnection()) {

            DatabaseMetaData metaData = connection.getMetaData();

            return hasColumn(metaData, "commission_details", "base_commission_amount")

                    || hasColumn(metaData, "COMMISSION_DETAILS", "BASE_COMMISSION_AMOUNT");

        }

    }



    private boolean hasSalesGroupColumn() throws Exception {

        try (Connection connection = dataSource.getConnection()) {

            DatabaseMetaData metaData = connection.getMetaData();

            return hasColumn(metaData, "commission_details", "sales_group")

                    || hasColumn(metaData, "COMMISSION_DETAILS", "SALES_GROUP");

        }

    }



    private boolean hasColumn(DatabaseMetaData metaData, String tableName, String columnName) throws Exception {

        try (ResultSet columns = metaData.getColumns(null, null, tableName, columnName)) {

            return columns.next();

        }

    }

}


