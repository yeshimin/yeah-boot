package com.yeshimin.yeahboot.generator.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.generator.domain.vo.ColumnMetaVo;
import com.yeshimin.yeahboot.generator.domain.vo.TableMetaVo;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 表元数据读取。只访问 information_schema，不执行任何 DDL/DML。
 */
@Service
@RequiredArgsConstructor
public class TableMetadataService {

    private static final Pattern TABLE_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]+$");

    private static final long MAX_PAGE_SIZE = 200L;

    private final JdbcTemplate jdbcTemplate;

    /**
     * 分页查询当前 schema 下的业务表
     */
    public Page<TableMetaVo> queryTables(String keyword, long current, long size) {
        String schema = this.currentSchema();
        StringBuilder condition = new StringBuilder(
                " FROM information_schema.tables WHERE table_schema = ? AND table_type = 'BASE TABLE'");
        List<Object> args = new ArrayList<>();
        args.add(schema);

        if (StrUtil.isNotBlank(keyword)) {
            condition.append(" AND (table_name LIKE ? OR table_comment LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*)" + condition, Long.class, args.toArray());

        long safeSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        long safeCurrent = Math.max(current, 1L);
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(safeSize);
        pageArgs.add((safeCurrent - 1L) * safeSize);

        List<TableMetaVo> records = jdbcTemplate.query(
                "SELECT table_name, table_comment, engine, table_collation,"
                        + " DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s') AS create_time"
                        + condition + " ORDER BY table_name LIMIT ? OFFSET ?",
                (rs, rowNum) -> {
                    TableMetaVo vo = new TableMetaVo();
                    vo.setTableName(rs.getString("table_name"));
                    vo.setTableComment(rs.getString("table_comment"));
                    vo.setEngine(rs.getString("engine"));
                    vo.setCollation(rs.getString("table_collation"));
                    vo.setCreateTime(rs.getString("create_time"));
                    return vo;
                },
                pageArgs.toArray());

        Page<TableMetaVo> page = new Page<>(safeCurrent, safeSize, total == null ? 0L : total);
        page.setRecords(records);
        return page;
    }

    /**
     * 查询单表元数据
     */
    public TableMetaVo findTable(String tableName) {
        this.validateTable(tableName);
        return jdbcTemplate.queryForObject(
                "SELECT table_name, table_comment, engine, table_collation,"
                        + " DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s') AS create_time"
                        + " FROM information_schema.tables"
                        + " WHERE table_schema = ? AND table_name = ?",
                (rs, rowNum) -> {
                    TableMetaVo vo = new TableMetaVo();
                    vo.setTableName(rs.getString("table_name"));
                    vo.setTableComment(rs.getString("table_comment"));
                    vo.setEngine(rs.getString("engine"));
                    vo.setCollation(rs.getString("table_collation"));
                    vo.setCreateTime(rs.getString("create_time"));
                    return vo;
                },
                this.currentSchema(), tableName);
    }

    /**
     * 查询表字段元数据
     */
    public List<ColumnMetaVo> listColumns(String tableName) {
        this.validateTable(tableName);
        return jdbcTemplate.query(
                "SELECT column_name, data_type, column_type, is_nullable, column_default,"
                        + " column_key, extra, column_comment, ordinal_position,"
                        + " character_maximum_length, numeric_precision, numeric_scale"
                        + " FROM information_schema.columns"
                        + " WHERE table_schema = ? AND table_name = ?"
                        + " ORDER BY ordinal_position",
                (rs, rowNum) -> {
                    ColumnMetaVo vo = new ColumnMetaVo();
                    vo.setColumnName(rs.getString("column_name"));
                    vo.setDataType(rs.getString("data_type"));
                    vo.setColumnType(rs.getString("column_type"));
                    vo.setNullable("YES".equalsIgnoreCase(rs.getString("is_nullable")));
                    vo.setColumnDefault(rs.getString("column_default"));
                    vo.setColumnKey(rs.getString("column_key"));
                    vo.setExtra(rs.getString("extra"));
                    vo.setComment(rs.getString("column_comment"));
                    vo.setOrdinalPosition(rs.getInt("ordinal_position"));
                    vo.setCharacterMaximumLength(this.getInteger(rs.getObject("character_maximum_length")));
                    vo.setNumericPrecision(this.getInteger(rs.getObject("numeric_precision")));
                    vo.setNumericScale(this.getInteger(rs.getObject("numeric_scale")));
                    return vo;
                },
                this.currentSchema(), tableName);
    }

    /**
     * 校验表名合法性及是否存在
     */
    public void validateTable(String tableName) {
        if (StrUtil.isBlank(tableName) || !TABLE_NAME_PATTERN.matcher(tableName).matches()) {
            throw new BaseException("表名不合法");
        }
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables"
                        + " WHERE table_schema = ? AND table_name = ? AND table_type = 'BASE TABLE'",
                Long.class, this.currentSchema(), tableName);
        if (count == null || count == 0) {
            throw new BaseException("表不存在：" + tableName);
        }
    }

    /**
     * 查询当前连接使用的 schema
     */
    public String currentSchema() {
        String schema = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
        if (StrUtil.isBlank(schema)) {
            throw new BaseException("无法获取当前数据库");
        }
        return schema;
    }

    // ================================================================================

    private Integer getInteger(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return null;
    }
}
