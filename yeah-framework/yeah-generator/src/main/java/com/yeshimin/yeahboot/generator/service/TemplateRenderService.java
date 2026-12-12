package com.yeshimin.yeahboot.generator.service;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateExceptionHandler;
import javax.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.StringWriter;

/**
 * FreeMarker 模板渲染
 */
@Slf4j
@Service
public class TemplateRenderService {

    private Configuration configuration;

    @PostConstruct
    public void init() {
        configuration = new Configuration(Configuration.DEFAULT_INCOMPATIBLE_IMPROVEMENTS);
        configuration.setClassLoaderForTemplateLoading(this.getClass().getClassLoader(), "templates");
        configuration.setDefaultEncoding("UTF-8");
        configuration.setNumberFormat("computer");
        configuration.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
    }

    /**
     * 渲染模板
     */
    public String render(String templatePath, Object model) {
        try {
            Template template = configuration.getTemplate(templatePath, "UTF-8");
            StringWriter writer = new StringWriter();
            template.process(model, writer);
            return writer.toString();
        } catch (Exception e) {
            log.error("模板渲染失败: {}", templatePath, e);
            String detail = e.getMessage();
            if (detail != null && !detail.trim().isEmpty()) {
                detail = detail.replaceAll("\\s+", " ").trim();
                if (detail.length() > 300) {
                    detail = detail.substring(0, 300) + "...";
                }
                throw new BaseException("模板渲染失败：" + templatePath + "，原因：" + detail);
            }
            throw new BaseException("模板渲染失败：" + templatePath);
        }
    }
}
