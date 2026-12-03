/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.report.html;


import static es.iti.wakamiti.report.html.HtmlReportGeneratorConfig.CSS_FILE;
import static es.iti.wakamiti.report.html.HtmlReportGeneratorConfig.EXTRA_INFO;
import static es.iti.wakamiti.report.html.HtmlReportGeneratorConfig.OUTPUT_FILE;
import static es.iti.wakamiti.report.html.HtmlReportGeneratorConfig.PREFIX;
import static es.iti.wakamiti.report.html.HtmlReportGeneratorConfig.TITLE;

import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.UnaryOperator;

import org.slf4j.Logger;

import ch.simschla.minify.css.CssMin;
import ch.simschla.minify.js.JsMin;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import es.iti.commons.jext.Extension;
import es.iti.wakamiti.api.WakamitiAPI;
import es.iti.wakamiti.api.event.Event;
import es.iti.wakamiti.api.extensions.Reporter;
import es.iti.wakamiti.api.imconfig.Configuration;
import es.iti.wakamiti.api.plan.PlanNodeSnapshot;
import es.iti.wakamiti.api.util.PathUtil;
import es.iti.wakamiti.api.util.WakamitiLogger;
import es.iti.wakamiti.report.html.factory.CountStepsMethod;
import es.iti.wakamiti.report.html.factory.DurationTemplateNumberFormatFactory;
import es.iti.wakamiti.report.html.factory.SumAllMethod;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import freemarker.template.TemplateExceptionHandler;


/**
 * Provides the Html Report Generator functionality used by Wakamiti.
 */
@Extension(
        provider = "es.iti.wakamiti",
        name = "html-report",
        version = "3.0"
)
public class HtmlReportGenerator implements Reporter {

    private static final Logger LOGGER = WakamitiLogger.forClass(HtmlReportGenerator.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .setSerializationInclusion(JsonInclude.Include.NON_NULL);

    private final freemarker.template.Configuration templateConfiguration;
    private String cssFile;
    private String outputFile;
    private String title;
    private Map<String, Object> parameters;

    /**
     * Creates a generator with a hardened FreeMarker configuration.
     * <p>
     * Templates are loaded from the context class loader using UTF-8, template
     * failures are propagated to the report boundary, and the custom
     * {@code duration} number format is registered.
     */
    public HtmlReportGenerator() {
        templateConfiguration = new freemarker.template.Configuration(freemarker.template.Configuration.VERSION_2_3_29);
        templateConfiguration.setDefaultEncoding("UTF-8");
        templateConfiguration.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        templateConfiguration.setLogTemplateExceptions(true);
        templateConfiguration.setWrapUncheckedExceptions(true);
        templateConfiguration.setFallbackOnNullLoopVariable(false);
        templateConfiguration.setClassLoaderForTemplateLoading(classLoader(), "/");
        templateConfiguration.setCustomNumberFormats(
                Collections.singletonMap("duration", DurationTemplateNumberFormatFactory.INSTANCE));
    }

    private static ClassLoader classLoader() {
        return Thread.currentThread().getContextClassLoader();
    }

    void setCssFile(
            String cssFile
    ) {
        this.cssFile = cssFile;
    }

    void setOutputFile(
            String outputFile
    ) {
        this.outputFile = outputFile;
    }

    void setTitle(
            String title
    ) {
        this.title = title;
    }

    /**
     * Applies report paths, title and arbitrary template parameters.
     * <p>
     * Values under the HTML report prefix are exposed directly to FreeMarker;
     * values under the extra-info prefix are grouped in the
     * {@code extra_info} template variable.
     *
     * @param configuration complete Wakamiti configuration
     */
    public void setConfiguration(
            Configuration configuration
    ) {
        configuration.get(CSS_FILE, String.class).ifPresent(this::setCssFile);
        configuration.get(OUTPUT_FILE, String.class).ifPresent(this::setOutputFile);
        configuration.get(TITLE, String.class).ifPresent(this::setTitle);
        var reportConfiguration = configuration.inner(PREFIX);
        this.parameters = new HashMap<>(reportConfiguration.asMap());
        var reportExtraInfoConfiguration = configuration.inner(EXTRA_INFO);
        this.parameters.put("extra_info", reportExtraInfoConfiguration.asMap());
    }

    @Override
    public void report(
            PlanNodeSnapshot rootNode
    ) {
        try {
            var resourceLoader = WakamitiAPI.instance().resourceLoader();
            Path output = resourceLoader.absolutePath(PathUtil.replaceTemporalPlaceholders(Path.of(Objects.requireNonNull(
                    this.outputFile,
                    "Output file not configured"
            ))));
            Map<String, Object> templateParameters = new HashMap<>(parameters == null ? Map.of() : parameters);
            templateParameters.put("globalStyle", readStyles());
            templateParameters.put("globalScript", readJavascript("lib/global.js"));
            templateParameters.put("chartsScript", readJavascript("lib/charts.js"));
            templateParameters.put("plan", rootNode.withoutChildren());
            templateParameters.put("planError", FilteredSnapshot.ownNodeError(rootNode));
            templateParameters.put("title", title);
            templateParameters.put("report_lang", Locale.getDefault().toLanguageTag());
            templateParameters.put("version", WakamitiAPI.instance().version());
            templateParameters.put("plugin_version", version());
            templateParameters.put("sum", new SumAllMethod());
            templateParameters.put("countSteps", new CountStepsMethod());
            templateParameters.put("data", asSafeEmbeddedJson(Map.of("c", FilteredSnapshot.of(rootNode.getChildren()))));

            File parent = output.toFile().getCanonicalFile().getParentFile();
            if (!parent.exists()) {
                parent.mkdirs();
            }

            try (var writer = new BufferedWriter(new FileWriter(output.toFile(), StandardCharsets.UTF_8))) {
                template("report.ftl").process(templateParameters, writer);
                WakamitiAPI.instance().publishEvent(Event.REPORT_OUTPUT_FILE_WRITTEN, output);
            }
        } catch (IOException | TemplateException e) {
            LOGGER.error("Error generating HTML report: {}", e.getMessage(), e);
        }
    }

    private String readStyles() {
        UnaryOperator<String> readStyle = (resource) -> {
            try (InputStream is = resource(resource)) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();

                CssMin.builder()
                        .inputStream(is)
                        .outputStream(baos)
                        .build()
                        .minify();

                return baos.toString();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        };
        String localCss = readStyle.apply("lib/normalize.css") + readStyle.apply("lib/global.css");
        if (this.cssFile != null && !this.cssFile.isBlank()) {
            localCss += readStyle.apply(this.cssFile);
        }
        return localCss;
    }

    private String readJavascript(
            String resource
    ) {
        try (InputStream is = resource(resource)) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();

            JsMin.builder()
                    .inputStream(is)
                    .outputStream(baos)
                    .build()
                    .minify();

            return baos.toString().replaceAll("[\n\r]", "");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private Template template(
            String resource
    ) throws IOException {
        return templateConfiguration.getTemplate(resource);
    }

    private InputStream resource(
            String resource
    ) {
        return Objects.requireNonNull(classLoader().getResourceAsStream(resource), "Resource not found: " + resource);
    }

    private String asSafeEmbeddedJson(
            Object value
    ) throws IOException {
        return OBJECT_MAPPER.writeValueAsString(value)
                .replace("<", "\\u003C")
                .replace(">", "\\u003E")
                .replace("&", "\\u0026")
                .replace("\u2028", "\\u2028")
                .replace("\u2029", "\\u2029");
    }

}
