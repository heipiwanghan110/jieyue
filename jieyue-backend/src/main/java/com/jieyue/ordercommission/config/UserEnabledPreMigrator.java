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
 * 修复 enabled 列以 bit(1) 追加到已有库时，历史用户全部被写成禁用的问题。
 */
@Component
@Profile("docker")
public class UserEnabledPreMigrator implements BeanPostProcessor {

    private final DataSource dataSource;
    private boolean migrated;

    public UserEnabledPreMigrator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        if (!migrated && "entityManagerFactory".equals(beanName)) {
            migrateEnabledWithSql();
            migrated = true;
        }
        return bean;
    }

    private void migrateEnabledWithSql() {
        try (Connection connection = dataSource.getConnection()) {
            if (!columnExists(connection, "user_accounts", "enabled")) {
                return;
            }
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("""
                        ALTER TABLE user_accounts
                        MODIFY COLUMN enabled TINYINT(1) NOT NULL DEFAULT 1
                        """);
                if (isMigrationArtifact(connection)) {
                    statement.executeUpdate("""
                            UPDATE user_accounts
                            SET enabled = 1
                            """);
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to migrate user enabled defaults", exception);
        }
    }

    private static boolean isMigrationArtifact(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("""
                     SELECT
                         COUNT(*) AS total,
                         SUM(CASE WHEN enabled = 1 THEN 1 ELSE 0 END) AS enabled_count
                     FROM user_accounts
                     """)) {
            if (!result.next()) {
                return false;
            }
            int total = result.getInt("total");
            int enabledCount = result.getInt("enabled_count");
            return total > 0 && enabledCount == 0;
        }
    }

    private static boolean columnExists(Connection connection, String tableName, String columnName) throws SQLException {
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet columns = metadata.getColumns(connection.getCatalog(), null, tableName, columnName)) {
            return columns.next();
        }
    }
}
