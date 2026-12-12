package com.yeshimin.yeahboot.generator.common.properties;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.util.List;

@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "yeah-boot.code-generator")
public class CodeGeneratorProperties {

    @PostConstruct
    public void init() {
        log.info("init [yeah-boot.code-generator] properties...author: {}, pack: {}, "
                        + "tablePrefix: {}, baseEntityFields: {}",
                author, pack, tablePrefix, baseEntityFields);
    }

    /**
     * 生成代码的作者
     */
    private String author;

    /**
     * 基础包名
     */
    private String pack;

    /**
     * 生成实体名时需要剔除的表前缀
     */
    private List<String> tablePrefix;

    /**
     * 生成实体时跳过的基础字段
     */
    private List<String> baseEntityFields;
}
