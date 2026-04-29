package com.dataplatform.datasource.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.druid.pool.DruidDataSource;
import com.dataplatform.common.enums.DataSourceTypeEnum;
import com.dataplatform.common.exception.BusinessException;
import com.dataplatform.datasource.IDataSource;
import com.dataplatform.entity.DataSourceConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MySQL数据源实现
 * 支持MySQL数据库的连接、读取、写入等操作
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Component
public class MysqlDataSource implements IDataSource {

    /**
     * 连接池缓存（数据源ID -> 连接池）
     */
    private final Map<Long, DataSource> dataSourceCache = new ConcurrentHashMap<>();

    @Override
    public String getType() {
        return DataSourceTypeEnum.MYSQL.name();
    }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try (Connection conn = getConnection(config)) {
            return conn != null && !conn.isClosed();
        } catch (Exception e) {
            log.error("测试MySQL连接失败: {}", e.getMessage(), e);
            return false;
        }
    }

    @Override
    public List<String> getTableNames(DataSourceConfig config) {
        List<String> tableNames = new ArrayList<>();
        String sql = "SELECT TABLE_NAME FROM information_schema.TABLES " +
                "WHERE TABLE_SCHEMA = ? AND TABLE_TYPE = 'BASE TABLE' ORDER BY TABLE_NAME";

        try (Connection conn = getConnection(config);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, config.getDatabase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tableNames.add(rs.getString("TABLE_NAME"));
                }
            }
        } catch (Exception e) {
            log.error("获取MySQL表名列表失败: {}", e.getMessage(), e);
            throw new BusinessException("获取表名列表失败: " + e.getMessage());
        }
        return tableNames;
    }

    @Override
    public Map<String, String> getTableFields(DataSourceConfig config, String tableName) {
        Map<String, String> fields = new LinkedHashMap<>();
        String sql = "SELECT COLUMN_NAME, DATA_TYPE, COLUMN_COMMENT FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? ORDER BY ORDINAL_POSITION";

        try (Connection conn = getConnection(config);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, config.getDatabase());
            ps.setString(2, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String columnName = rs.getString("COLUMN_NAME");
                    String dataType = rs.getString("DATA_TYPE");
                    String comment = rs.getString("COLUMN_COMMENT");
                    fields.put(columnName, dataType + (StrUtil.isNotBlank(comment) ? "(" + comment + ")" : ""));
                }
            }
        } catch (Exception e) {
            log.error("获取MySQL表字段信息失败: {}", e.getMessage(), e);
            throw new BusinessException("获取表字段信息失败: " + e.getMessage());
        }
        return fields;
    }

    @Override
    public List<Map<String, Object>> readData(DataSourceConfig config, String tableName, List<String> fields) {
        return readData(config, tableName, fields, null);
    }

    @Override
    public List<Map<String, Object>> readData(DataSourceConfig config, String tableName, List<String> fields, String filter) {
        List<Map<String, Object>> dataList = new ArrayList<>();
        
        // 构建查询SQL
        StringBuilder sql = new StringBuilder("SELECT ");
        if (fields == null || fields.isEmpty()) {
            sql.append("*");
        } else {
            sql.append(String.join(", ", fields));
        }
        sql.append(" FROM ").append(tableName);
        
        if (StrUtil.isNotBlank(filter)) {
            sql.append(" WHERE ").append(filter);
        }

        try (Connection conn = getConnection(config);
             PreparedStatement ps = conn.prepareStatement(sql.toString());
             ResultSet rs = ps.executeQuery()) {
            
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();
            
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    String columnName = metaData.getColumnLabel(i);
                    Object value = rs.getObject(i);
                    row.put(columnName, value);
                }
                dataList.add(row);
            }
        } catch (Exception e) {
            log.error("读取MySQL数据失败: {}", e.getMessage(), e);
            throw new BusinessException("读取数据失败: " + e.getMessage());
        }
        return dataList;
    }

    @Override
    public long writeData(DataSourceConfig config, String tableName, List<Map<String, Object>> data) {
        if (data == null || data.isEmpty()) {
            return 0;
        }
        
        long successCount = 0;
        Connection conn = null;
        PreparedStatement ps = null;
        
        try {
            conn = getConnection(config);
            conn.setAutoCommit(false);
            
            Map<String, Object> sampleRow = data.get(0);
            List<String> columns = new ArrayList<>(sampleRow.keySet());
            
            // 构建INSERT SQL
            StringBuilder sql = new StringBuilder("INSERT INTO ");
            sql.append(tableName).append(" (");
            sql.append(String.join(", ", columns));
            sql.append(") VALUES (");
            sql.append(String.join(", ", Collections.nCopies(columns.size(), "?")));
            sql.append(")");
            
            ps = conn.prepareStatement(sql.toString());
            
            int batchCount = 0;
            int batchSize = 1000;
            
            for (Map<String, Object> row : data) {
                for (int i = 0; i < columns.size(); i++) {
                    ps.setObject(i + 1, row.get(columns.get(i)));
                }
                ps.addBatch();
                batchCount++;
                
                if (batchCount % batchSize == 0) {
                    int[] results = ps.executeBatch();
                    for (int result : results) {
                        if (result > 0) {
                            successCount += result;
                        }
                    }
                    conn.commit();
                    batchCount = 0;
                }
            }
            
            if (batchCount > 0) {
                int[] results = ps.executeBatch();
                for (int result : results) {
                    if (result > 0) {
                        successCount += result;
                    }
                }
                conn.commit();
            }
            
        } catch (Exception e) {
            log.error("写入MySQL数据失败: {}", e.getMessage(), e);
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ex) {
                log.error("回滚事务失败: {}", ex.getMessage());
            }
            throw new BusinessException("写入数据失败: " + e.getMessage());
        } finally {
            try {
                if (ps != null) ps.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                log.error("关闭连接失败: {}", e.getMessage());
            }
        }
        return successCount;
    }

    @Override
    public long updateData(DataSourceConfig config, String tableName, List<Map<String, Object>> data, String keyField) {
        if (data == null || data.isEmpty() || StrUtil.isBlank(keyField)) {
            return 0;
        }
        
        long successCount = 0;
        Connection conn = null;
        PreparedStatement ps = null;
        
        try {
            conn = getConnection(config);
            conn.setAutoCommit(false);
            
            Map<String, Object> sampleRow = data.get(0);
            List<String> columns = new ArrayList<>(sampleRow.keySet());
            columns.remove(keyField);
            
            // 构建UPDATE SQL
            StringBuilder sql = new StringBuilder("UPDATE ");
            sql.append(tableName).append(" SET ");
            for (int i = 0; i < columns.size(); i++) {
                sql.append(columns.get(i)).append(" = ?");
                if (i < columns.size() - 1) {
                    sql.append(", ");
                }
            }
            sql.append(" WHERE ").append(keyField).append(" = ?");
            
            ps = conn.prepareStatement(sql.toString());
            
            int batchCount = 0;
            int batchSize = 1000;
            
            for (Map<String, Object> row : data) {
                for (int i = 0; i < columns.size(); i++) {
                    ps.setObject(i + 1, row.get(columns.get(i)));
                }
                ps.setObject(columns.size() + 1, row.get(keyField));
                ps.addBatch();
                batchCount++;
                
                if (batchCount % batchSize == 0) {
                    int[] results = ps.executeBatch();
                    for (int result : results) {
                        if (result > 0) {
                            successCount += result;
                        }
                    }
                    conn.commit();
                    batchCount = 0;
                }
            }
            
            if (batchCount > 0) {
                int[] results = ps.executeBatch();
                for (int result : results) {
                    if (result > 0) {
                        successCount += result;
                    }
                }
                conn.commit();
            }
            
        } catch (Exception e) {
            log.error("更新MySQL数据失败: {}", e.getMessage(), e);
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ex) {
                log.error("回滚事务失败: {}", ex.getMessage());
            }
            throw new BusinessException("更新数据失败: " + e.getMessage());
        } finally {
            try {
                if (ps != null) ps.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                log.error("关闭连接失败: {}", e.getMessage());
            }
        }
        return successCount;
    }

    @Override
    public long deleteData(DataSourceConfig config, String tableName, List<Object> keyValues, String keyField) {
        if (keyValues == null || keyValues.isEmpty() || StrUtil.isBlank(keyField)) {
            return 0;
        }
        
        long successCount = 0;
        Connection conn = null;
        PreparedStatement ps = null;
        
        try {
            conn = getConnection(config);
            conn.setAutoCommit(false);
            
            String sql = "DELETE FROM " + tableName + " WHERE " + keyField + " = ?";
            ps = conn.prepareStatement(sql);
            
            int batchSize = 1000;
            for (int i = 0; i < keyValues.size(); i++) {
                ps.setObject(1, keyValues.get(i));
                ps.addBatch();
                
                if ((i + 1) % batchSize == 0 || i == keyValues.size() - 1) {
                    int[] results = ps.executeBatch();
                    for (int result : results) {
                        if (result > 0) {
                            successCount += result;
                        }
                    }
                    conn.commit();
                }
            }
            
        } catch (Exception e) {
            log.error("删除MySQL数据失败: {}", e.getMessage(), e);
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ex) {
                log.error("回滚事务失败: {}", ex.getMessage());
            }
            throw new BusinessException("删除数据失败: " + e.getMessage());
        } finally {
            try {
                if (ps != null) ps.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                log.error("关闭连接失败: {}", e.getMessage());
            }
        }
        return successCount;
    }

    @Override
    public long getCount(DataSourceConfig config, String tableName) {
        return getCount(config, tableName, null);
    }

    @Override
    public long getCount(DataSourceConfig config, String tableName, String filter) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM ").append(tableName);
        if (StrUtil.isNotBlank(filter)) {
            sql.append(" WHERE ").append(filter);
        }
        
        try (Connection conn = getConnection(config);
             PreparedStatement ps = conn.prepareStatement(sql.toString());
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getLong(1);
            }
        } catch (Exception e) {
            log.error("获取MySQL记录数失败: {}", e.getMessage(), e);
            throw new BusinessException("获取记录数失败: " + e.getMessage());
        }
        return 0;
    }

    @Override
    public void close() {
        // MySQL连接由连接池管理，不需要手动关闭
    }

    /**
     * 获取数据库连接
     */
    private Connection getConnection(DataSourceConfig config) throws SQLException {
        if (config.getId() != null && dataSourceCache.containsKey(config.getId())) {
            return dataSourceCache.get(config.getId()).getConnection();
        }
        
        String jdbcUrl = config.getJdbcUrl();
        if (StrUtil.isBlank(jdbcUrl)) {
            jdbcUrl = String.format("jdbc:mysql://%s:%d/%s?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai",
                    config.getHost(), config.getPort(), config.getDatabase());
        }
        
        DruidDataSource dataSource = new DruidDataSource();
        dataSource.setUrl(jdbcUrl);
        dataSource.setUsername(config.getUsername());
        dataSource.setPassword(config.getPassword());
        dataSource.setDriverClassName(StrUtil.isNotBlank(config.getDriverClass()) ? config.getDriverClass() : "com.mysql.cj.jdbc.Driver");
        
        // 连接池配置
        dataSource.setInitialSize(1);
        dataSource.setMinIdle(1);
        dataSource.setMaxActive(config.getMaxConnections() != null ? config.getMaxConnections() : 10);
        dataSource.setMaxWait(30000);
        
        if (config.getId() != null) {
            dataSourceCache.put(config.getId(), dataSource);
        }
        
        return dataSource.getConnection();
    }
}
