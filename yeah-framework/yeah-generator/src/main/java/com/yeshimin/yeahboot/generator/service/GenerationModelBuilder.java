package com.yeshimin.yeahboot.generator.service;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.generator.common.properties.CodeGeneratorProperties;
import com.yeshimin.yeahboot.generator.domain.dto.EnumOptionDto;
import com.yeshimin.yeahboot.generator.domain.dto.FieldConfigDto;
import com.yeshimin.yeahboot.generator.domain.dto.GenerationRequestDto;
import com.yeshimin.yeahboot.generator.domain.dto.TableGenerationDto;
import com.yeshimin.yeahboot.generator.domain.vo.ColumnMetaVo;
import com.yeshimin.yeahboot.generator.domain.vo.TableMetaVo;
import com.yeshimin.yeahboot.generator.domain.model.ColumnModel;
import com.yeshimin.yeahboot.generator.domain.model.GenerationModel;
import com.yeshimin.yeahboot.generator.domain.model.TableModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 把表元数据与用户配置转换为模板模型
 */
@Service
@RequiredArgsConstructor
public class GenerationModelBuilder {

    private static final Pattern MODULE_NAME_PATTERN = Pattern.compile("^[a-z][a-z0-9]*$");

    private static final Pattern PACKAGE_PATTERN = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_.]*$");

    private static final Pattern ENTITY_NAME_PATTERN = Pattern.compile("^[A-Z][A-Za-z0-9]*$");

    private static final Pattern DOMAIN_NAME_PATTERN = Pattern.compile("^[a-z][a-z0-9-]*$");

    private static final Pattern ENUM_PATTERN = Pattern.compile("(\\d+)\\s*-\\s*([^\\s,，;；、]+)");

    private static final Pattern SENSITIVE_PATTERN = Pattern.compile(
            "(^|_)(password|passwd|pwd|secret|token|salt|private_key)($|_)",
            Pattern.CASE_INSENSITIVE);

    private static final Set<String> TEXT_TYPES = new HashSet<>(Arrays.asList(
            "text", "mediumtext", "longtext", "tinytext", "blob", "mediumblob", "longblob", "tinyblob"));

    private static final Set<String> NUMERIC_TYPES = new HashSet<>(Arrays.asList(
            "Integer", "Long", "Double", "BigDecimal"));

    private final CodeGeneratorProperties properties;

    private final TableMetadataService tableMetadataService;

    /**
     * 构建生成模型
     */
    public GenerationModel build(GenerationRequestDto request) {
        String businessModule = StrUtil.blankToDefault(request.getBusinessModule(),
                this.resolveBusinessModule(request.getTables().get(0).getTableName()));
        if (!MODULE_NAME_PATTERN.matcher(businessModule).matches()) {
            throw new BaseException("业务模块名只能以小写字母开头，且只能包含小写字母和数字");
        }
        String dataModule = StrUtil.blankToDefault(request.getDataModule(), "data");
        if (!MODULE_NAME_PATTERN.matcher(dataModule).matches()) {
            throw new BaseException("数据模块名只能以小写字母开头，且只能包含小写字母和数字");
        }
        String basePackage = StrUtil.blankToDefault(request.getBasePackage(), properties.getPack());
        if (StrUtil.isBlank(basePackage) || !PACKAGE_PATTERN.matcher(basePackage).matches()) {
            throw new BaseException("基础包名不合法");
        }

        GenerationModel model = new GenerationModel();
        model.setBasePackage(basePackage);
        model.setDataModule(dataModule);
        model.setDataArtifactId("yeah-biz-" + dataModule);
        model.setDataPackage(basePackage + "." + dataModule);
        model.setBusinessModule(businessModule);
        model.setBusinessPackage(basePackage + "." + businessModule);
        model.setArtifactId("yeah-biz-" + businessModule);
        model.setAuthor(StrUtil.blankToDefault(request.getAuthor(), properties.getAuthor()));
        model.setGenerateFrontend(!Boolean.FALSE.equals(request.getGenerateFrontend()));
        model.setMenuParentName(StrUtil.nullToEmpty(request.getMenuParentName()));
        model.setMenuParentPath(StrUtil.blankToDefault(request.getMenuParentPath(), ""));
        model.setMenuSort(request.getMenuSort() == null ? 100 : request.getMenuSort());
        model.setApiGroupName(StrUtil.blankToDefault(request.getApiGroupName(), businessModule + "接口"));
        model.setRoleCodes(this.resolveRoleCodes(request.getRoleCodes()));

        for (TableGenerationDto tableDto : request.getTables()) {
            model.getTables().add(this.buildTable(tableDto));
        }
        return model;
    }

    /**
     * 查询表选择后的默认配置
     */
    public TableGenerationDto defaultConfig(String tableName) {
        TableMetaVo table = tableMetadataService.findTable(tableName);
        List<ColumnMetaVo> columns = tableMetadataService.listColumns(tableName);
        String entityName = this.resolveEntityName(tableName);
        String domainName = this.toDomainName(entityName);

        TableGenerationDto dto = new TableGenerationDto();
        dto.setTableName(tableName);
        dto.setTableComment(table.getTableComment());
        dto.setBusinessModule(this.resolveBusinessModule(tableName));
        dto.setEntityName(entityName + "Entity");
        dto.setDomainName(domainName);
        dto.setPageTitle(StrUtil.blankToDefault(table.getTableComment(), entityName));
        dto.setRoutePath("/" + domainName);
        dto.setIcon("Document");
        dto.setFields(columns.stream()
                .filter(column -> !this.isBaseField(this.resolvePropertyName(column.getColumnName())))
                .map(column -> this.toFieldConfig(column, null))
                .collect(Collectors.toList()));
        return dto;
    }

    // ================================================================================

    private TableModel buildTable(TableGenerationDto dto) {
        tableMetadataService.validateTable(dto.getTableName());
        TableMetaVo tableMeta = tableMetadataService.findTable(dto.getTableName());
        List<ColumnMetaVo> rawColumns = tableMetadataService.listColumns(dto.getTableName());

        String entityClassName = this.resolveEntityClassName(dto.getTableName(), dto.getEntityName());
        String entityName = this.toEntityBaseName(entityClassName);
        String entityVar = StrUtil.lowerFirst(entityName);
        String domainName = StrUtil.blankToDefault(dto.getDomainName(), this.toDomainName(entityName));
        if (!DOMAIN_NAME_PATTERN.matcher(domainName).matches()) {
            throw new BaseException("前端域名称只能以小写字母开头，且只能包含小写字母、数字和短横线");
        }
        String routePath = StrUtil.blankToDefault(dto.getRoutePath(), "/" + domainName);
        if (!routePath.startsWith("/")) {
            routePath = "/" + routePath;
        }

        TableModel table = new TableModel();
        table.setTableName(dto.getTableName());
        table.setTableComment(StrUtil.blankToDefault(tableMeta.getTableComment(), entityName));
        table.setEntityName(entityName);
        table.setEntityClassName(entityClassName);
        table.setEntityVar(entityVar);
        table.setDomainName(domainName);
        table.setApiPath(entityVar);
        table.setPermissionPrefix("admin:" + entityVar);
        table.setPageTitle(StrUtil.blankToDefault(dto.getPageTitle(), table.getTableComment()));
        table.setRoutePath(routePath);
        table.setIcon(StrUtil.blankToDefault(dto.getIcon(), "Document"));

        Map<String, FieldConfigDto> fieldConfigMap = dto.getFields() == null
                ? Collections.emptyMap()
                : dto.getFields().stream()
                .filter(field -> StrUtil.isNotBlank(field.getColumnName()))
                .collect(Collectors.toMap(FieldConfigDto::getColumnName, Function.identity(), (left, right) -> right));

        for (ColumnMetaVo rawColumn : rawColumns) {
            ColumnModel column = this.toColumnModel(rawColumn, fieldConfigMap.get(rawColumn.getColumnName()));
            table.getAllColumns().add(column);

            if (this.isBaseField(column.getPropertyName())) {
                continue;
            }

            table.getColumns().add(column);
            table.getFormColumns().add(column);
            if (column.isListVisible()) {
                table.getListColumns().add(column);
            }
            if (column.isQueryVisible()) {
                table.getQueryColumns().add(column);
            }
            this.markColumnFlags(table, column);
        }

        if (table.getColumns().isEmpty()) {
            throw new BaseException("表 " + dto.getTableName() + " 没有可用于生成业务字段的列");
        }
        return table;
    }

    private ColumnModel toColumnModel(ColumnMetaVo rawColumn, FieldConfigDto config) {
        ColumnModel column = new ColumnModel();
        column.setColumnName(rawColumn.getColumnName());
        column.setPropertyName(this.resolvePropertyName(rawColumn.getColumnName()));
        column.setDataType(rawColumn.getDataType());
        column.setColumnType(rawColumn.getColumnType());
        column.setColumnDefault(rawColumn.getColumnDefault());
        column.setNullable(Boolean.TRUE.equals(rawColumn.getNullable()));
        column.setPrimaryKey("PRI".equalsIgnoreCase(rawColumn.getColumnKey()));
        column.setLength(rawColumn.getCharacterMaximumLength());
        column.setJavaType(this.resolveJavaType(rawColumn));
        column.setTsType(this.resolveTsType(column.getJavaType()));
        column.setComment(StrUtil.blankToDefault(rawColumn.getComment(), column.getPropertyName()));
        column.setLabel(this.resolveColumnLabel(rawColumn.getComment(), column.getPropertyName()));
        column.setEnumOptions(this.parseEnumOptions(rawColumn.getComment()));
        column.setEnumValueNumeric(NUMERIC_TYPES.contains(column.getJavaType()));
        column.setRequired(!column.isNullable() && rawColumn.getColumnDefault() == null);
        column.setUnique("UNI".equalsIgnoreCase(rawColumn.getColumnKey()));
        // 敏感字段默认不进入列表和查询，避免密码、令牌等明文暴露
        column.setSensitive(this.isSensitiveColumn(rawColumn.getColumnName()));
        column.setListVisible(!column.isSensitive() && !this.isTextType(rawColumn.getDataType()));
        column.setQueryVisible(!column.isSensitive() && !this.isTextType(rawColumn.getDataType()));
        column.setQueryType("String".equals(column.getJavaType()) ? "LIKE" : "EQ");
        column.setComponent(this.resolveComponent(column));

        if (config != null) {
            if (StrUtil.isNotBlank(config.getPropertyName())) {
                column.setPropertyName(StrUtil.lowerFirst(StrUtil.toCamelCase(config.getPropertyName().trim())));
            }
            if (StrUtil.isNotBlank(config.getLabel())) {
                column.setLabel(config.getLabel().trim());
            }
            if (StrUtil.isNotBlank(config.getComponent())) {
                column.setComponent(config.getComponent().trim());
            }
            if (config.getRequired() != null) {
                column.setRequired(config.getRequired());
            }
            if (config.getListVisible() != null) {
                column.setListVisible(config.getListVisible());
            }
            if (config.getQueryVisible() != null) {
                column.setQueryVisible(config.getQueryVisible());
            }
            if (StrUtil.isNotBlank(config.getQueryType())) {
                column.setQueryType(config.getQueryType().trim());
            }
            if (config.getUnique() != null) {
                column.setUnique(config.getUnique());
            }
            if (config.getEnumOptions() != null) {
                column.setEnumOptions(config.getEnumOptions());
            }
        }
        return column;
    }

    private FieldConfigDto toFieldConfig(ColumnMetaVo rawColumn, FieldConfigDto config) {
        ColumnModel column = this.toColumnModel(rawColumn, config);
        FieldConfigDto dto = new FieldConfigDto();
        dto.setColumnName(column.getColumnName());
        dto.setPropertyName(column.getPropertyName());
        dto.setLabel(column.getLabel());
        dto.setDataType(column.getDataType());
        dto.setColumnType(column.getColumnType());
        dto.setJavaType(column.getJavaType());
        dto.setTsType(column.getTsType());
        dto.setComponent(column.getComponent());
        dto.setRequired(column.isRequired());
        dto.setListVisible(column.isListVisible());
        dto.setQueryVisible(column.isQueryVisible());
        dto.setQueryType(column.getQueryType());
        dto.setUnique(column.isUnique());
        dto.setLength(column.getLength());
        dto.setEnumOptions(column.getEnumOptions());
        return dto;
    }

    /**
     * 解析授权角色编码，空则回退默认 admin
     */
    private List<String> resolveRoleCodes(List<String> roleCodes) {
        if (roleCodes == null) {
            return Collections.singletonList("admin");
        }
        List<String> resolved = roleCodes.stream()
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
        return resolved.isEmpty() ? Collections.singletonList("admin") : resolved;
    }

    private String resolveEntityName(String tableName) {
        String name = tableName;
        List<String> prefixes = properties.getTablePrefix();
        if (prefixes != null) {
            for (String prefix : prefixes) {
                if (StrUtil.isNotBlank(prefix) && name.startsWith(prefix)) {
                    name = name.substring(prefix.length());
                    break;
                }
            }
        }
        return StrUtil.upperFirst(StrUtil.toCamelCase(name));
    }

    /**
     * 解析实体类名，统一以 Entity 结尾
     */
    private String resolveEntityClassName(String tableName, String customEntityName) {
        String entityClassName = StrUtil.isNotBlank(customEntityName)
                ? StrUtil.upperFirst(StrUtil.toCamelCase(customEntityName.trim()))
                : this.resolveEntityName(tableName);
        if (!entityClassName.endsWith("Entity")) {
            entityClassName += "Entity";
        }
        String baseName = this.toEntityBaseName(entityClassName);
        if (!ENTITY_NAME_PATTERN.matcher(baseName).matches()) {
            throw new BaseException("实体名只能以大写字母开头，且只能包含字母和数字");
        }
        return entityClassName;
    }

    /**
     * 去掉实体类名的 Entity 后缀
     */
    private String toEntityBaseName(String entityClassName) {
        return entityClassName.substring(0, entityClassName.length() - "Entity".length());
    }

    /**
     * 从表名推导业务模块名，例如 order_item -> order
     */
    private String resolveBusinessModule(String tableName) {
        String name = tableName;
        List<String> prefixes = properties.getTablePrefix();
        if (prefixes != null) {
            for (String prefix : prefixes) {
                if (StrUtil.isNotBlank(prefix) && name.startsWith(prefix)) {
                    name = name.substring(prefix.length());
                    break;
                }
            }
        }
        int index = name.indexOf('_');
        String module = index > 0 ? name.substring(0, index) : name;
        module = module.toLowerCase();
        if (!MODULE_NAME_PATTERN.matcher(module).matches()) {
            throw new BaseException("无法从表名推导业务模块名，请手动填写");
        }
        return module;
    }

    private String toDomainName(String entityName) {
        return StrUtil.toUnderlineCase(entityName).replace('_', '-').toLowerCase();
    }

    private String resolvePropertyName(String columnName) {
        return StrUtil.lowerFirst(StrUtil.toCamelCase(columnName));
    }

    private boolean isBaseField(String propertyName) {
        if ("id".equals(propertyName)) {
            return true;
        }
        List<String> baseFields = properties.getBaseEntityFields();
        return baseFields != null && baseFields.contains(propertyName);
    }

    private String resolveJavaType(ColumnMetaVo column) {
        String dataType = StrUtil.nullToEmpty(column.getDataType()).toLowerCase();
        String columnType = StrUtil.nullToEmpty(column.getColumnType()).toLowerCase();
        if ("tinyint".equals(dataType) && columnType.startsWith("tinyint(1)")) {
            return "Boolean";
        }
        switch (dataType) {
            case "bigint":
                return "Long";
            case "int":
            case "integer":
            case "mediumint":
            case "smallint":
                return "Integer";
            case "tinyint":
                return "Integer";
            case "decimal":
            case "numeric":
                return "BigDecimal";
            case "float":
            case "double":
                return "Double";
            case "date":
                return "LocalDate";
            case "datetime":
            case "timestamp":
                return "LocalDateTime";
            case "time":
                return "LocalTime";
            case "bit":
                return "Boolean";
            default:
                return "String";
        }
    }

    private String resolveTsType(String javaType) {
        switch (javaType) {
            case "Boolean":
                return "boolean";
            case "Long":
            case "Integer":
            case "Double":
            case "BigDecimal":
                return "number";
            default:
                return "string";
        }
    }

    private String resolveComponent(ColumnModel column) {
        if (column.getEnumOptions() != null && column.getEnumOptions().size() >= 2) {
            return "select";
        }
        switch (column.getJavaType()) {
            case "Boolean":
                return "switch";
            case "LocalDate":
                return "date-picker";
            case "LocalDateTime":
                return "datetime-picker";
            case "LocalTime":
                return "time-picker";
            case "Integer":
            case "Long":
            case "Double":
            case "BigDecimal":
                return "input-number";
            default:
                return this.isTextType(column.getDataType()) ? "textarea" : "input";
        }
    }

    /**
     * 解析列显示名，去掉注释中的枚举值说明
     * 例如：性别：0-未知 1-男性 2-女性 -> 性别
     */
    private String resolveColumnLabel(String comment, String propertyName) {
        if (StrUtil.isBlank(comment)) {
            return propertyName;
        }
        Matcher matcher = ENUM_PATTERN.matcher(comment);
        if (!matcher.find()) {
            return comment.trim();
        }
        String label = comment.substring(0, matcher.start()).trim();
        while (!label.isEmpty()
                && "：:，,；;、-—()（）[]【】".indexOf(label.charAt(label.length() - 1)) >= 0) {
            label = label.substring(0, label.length() - 1).trim();
        }
        return StrUtil.blankToDefault(label, propertyName);
    }

    private List<EnumOptionDto> parseEnumOptions(String comment) {
        if (StrUtil.isBlank(comment)) {
            return new ArrayList<>();
        }
        List<EnumOptionDto> options = new ArrayList<>();
        Matcher matcher = ENUM_PATTERN.matcher(comment);
        while (matcher.find()) {
            EnumOptionDto option = new EnumOptionDto();
            option.setValue(matcher.group(1));
            option.setLabel(matcher.group(2));
            options.add(option);
        }
        return options.size() >= 2 ? options : new ArrayList<>();
    }

    private boolean isTextType(String dataType) {
        return dataType != null && TEXT_TYPES.contains(dataType.toLowerCase());
    }

    /**
     * 判断是否敏感字段
     */
    private boolean isSensitiveColumn(String columnName) {
        return columnName != null && SENSITIVE_PATTERN.matcher(columnName).find();
    }

    private void markColumnFlags(TableModel table, ColumnModel column) {
        if (column.isSensitive()) {
            table.setHasSensitive(true);
        }
        switch (column.getJavaType()) {
            case "BigDecimal":
                table.setHasBigDecimal(true);
                break;
            case "LocalDate":
                table.setHasLocalDate(true);
                break;
            case "LocalDateTime":
                table.setHasLocalDateTime(true);
                break;
            case "LocalTime":
                table.setHasLocalTime(true);
                break;
            default:
                break;
        }
        if (column.isRequired()) {
            if ("String".equals(column.getJavaType())) {
                table.setHasRequiredString(true);
            } else {
                table.setHasRequiredNonString(true);
            }
        }
        if ("String".equals(column.getJavaType())
                && column.getLength() != null && column.getLength() > 0) {
            table.setHasStringLength(true);
        }
    }
}
