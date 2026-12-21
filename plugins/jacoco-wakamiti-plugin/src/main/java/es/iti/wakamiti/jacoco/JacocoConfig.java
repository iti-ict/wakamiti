/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.jacoco;


import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import es.iti.commons.jext.Extension;
import es.iti.wakamiti.api.WakamitiException;
import es.iti.wakamiti.api.extensions.ConfigContributor;
import es.iti.wakamiti.api.imconfig.Configuration;
import es.iti.wakamiti.api.imconfig.Configurer;
import es.iti.wakamiti.api.util.PathUtil;


/**
 * Stores the configuration used by the Jacoco Config component.
 */
@Extension(
        provider = "es.iti.wakamiti",
        name = "jacoco-config",
        version = "3.1"
)
public class JacocoConfig implements ConfigContributor<JacocoReporter> {

    private static final int MAX_IPV4_OCTET = 255;
    private static final int MAX_PORT = 65535;
    private static final int MAX_HOST_LENGTH = 253;
    private static final Pattern HOST_LABEL_PATTERN = Pattern.compile(
            "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
    );
    private static final Pattern DOT_PATTERN = Pattern.compile("\\.");
    private static final Pattern IPV4_PATTERN = Pattern.compile("^(?:\\d{1,3}\\.){3}\\d{1,3}$");
    private static final Pattern PORT_PATTERN = Pattern.compile("\\d{1,5}");

    /** Configuration key for the JaCoCo agent dump endpoints. */
    public static final String JACOCO_HOSTS = "jacoco.dump.hosts";
    /** Configuration key for the destination of the downloaded execution-data file. */
    public static final String JACOCO_OUTPUT = "jacoco.dump.output";
    /** Configuration key for retries when connecting to the JaCoCo agent. */
    public static final String JACOCO_RETRIES = "jacoco.dump.retries";
    /** Configuration key for the generated JaCoCo XML report path. */
    public static final String JACOCO_XML = "jacoco.report.xml";
    /** Configuration key for the generated JaCoCo CSV report path. */
    public static final String JACOCO_CSV = "jacoco.report.csv";
    /** Configuration key for the generated JaCoCo HTML report directory. */
    public static final String JACOCO_HTML = "jacoco.report.html";
    /** Configuration key containing class-file roots analyzed for coverage. */
    public static final String JACOCO_CLASSES = "jacoco.report.classes";
    /** Configuration key containing source roots linked from coverage reports. */
    public static final String JACOCO_SOURCES = "jacoco.report.sources";
    /**
     * Configuration key containing the report modules, each one with its own {@code classes} and {@code sources}.
     */
    public static final String JACOCO_MODULES = "jacoco.report.modules";
    /** Configuration key for the source tab width used by the HTML report. */
    public static final String JACOCO_TABWITH = "jacoco.report.tabwith";
    /** Configuration key for the logical bundle name displayed in reports. */
    public static final String JACOCO_NAME = "jacoco.report.name";
    /** Configuration key controlling how execution data is merged. */
    public static final String JACOCO_MERGE = "jacoco.report.merge";

    @Override
    public Configuration defaultConfiguration() {
        return Configuration.factory().fromPairs(
                JACOCO_HOSTS, "localhost:6300",
                JACOCO_RETRIES, "10",
                JACOCO_OUTPUT, ".",
                JACOCO_TABWITH, "4",
                JACOCO_NAME, "JaCoCo Coverage Report",
                JACOCO_MERGE, JacocoMergeMode.NONE.name()
        );
    }

    @Override
    public Configurer<JacocoReporter> configurer() {
        return this::configure;
    }

    private void configure(
            JacocoReporter reporter,
            Configuration configuration
    ) {
        JacocoMergeMode mergeMode = mergeMode(configuration);
        reporter.setHosts(validatedHosts(configuration, mergeMode));
        reporter.setMergeMode(mergeMode);
        configuration.get(JACOCO_RETRIES, Integer.class).ifPresent(reporter::setRetries);
        configuration.get(JACOCO_OUTPUT, Path.class)
                .map(PathUtil::replaceTemporalPlaceholders)
                .ifPresent(reporter::setOutput);
        configuration.get(JACOCO_XML, Path.class)
                .map(PathUtil::replaceTemporalPlaceholders)
                .ifPresent(reporter::setXml);
        configuration.get(JACOCO_CSV, Path.class)
                .map(PathUtil::replaceTemporalPlaceholders)
                .ifPresent(reporter::setCsv);
        configuration.get(JACOCO_HTML, Path.class)
                .map(PathUtil::replaceTemporalPlaceholders)
                .ifPresent(reporter::setHtml);
        Set<String> moduleNames = moduleNames(configuration);
        if (moduleNames.isEmpty()) {
            List<Path> classes = requiredListProperty(configuration, JACOCO_CLASSES, Path.class);
            classes.forEach(path -> validateDirectory(JACOCO_CLASSES, path));
            reporter.setClasses(classes);
            List<Path> sources = configuration.getList(JACOCO_SOURCES, Path.class);
            sources.forEach(path -> validateDirectory(JACOCO_SOURCES, path));
            reporter.setSources(sources);
        } else {
            rejectRootProperties(configuration);
            reporter.setClasses(List.of());
            reporter.setSources(List.of());
            reporter.setModules(modules(configuration, moduleNames));
        }
        configuration.get(JACOCO_TABWITH, Integer.class).ifPresent(reporter::setTabwidth);
        configuration.get(JACOCO_NAME, String.class).ifPresent(reporter::setName);
    }

    private Set<String> moduleNames(
            Configuration configuration
    ) {
        String prefix = JACOCO_MODULES + ".";
        Set<String> names = new LinkedHashSet<>();
        configuration.keyStream()
                .filter(key -> key.startsWith(prefix))
                .map(key -> key.substring(prefix.length()))
                .map(key -> key.contains(".") ? key.substring(0, key.indexOf('.')) : key)
                .forEach(names::add);
        return names;
    }

    private void rejectRootProperties(
            Configuration configuration
    ) {
        for (String property : List.of(JACOCO_CLASSES, JACOCO_SOURCES)) {
            if (!configuration.getList(property, String.class).isEmpty()) {
                throw new WakamitiException(
                        "Properties '{}' and '{}' are mutually exclusive",
                        JACOCO_MODULES,
                        property
                );
            }
        }
    }

    private Map<String, JacocoModule> modules(
            Configuration configuration,
            Set<String> names
    ) {
        Map<String, JacocoModule> modules = new LinkedHashMap<>();
        for (String name : names) {
            String classesProperty = JACOCO_MODULES + "." + name + ".classes";
            String sourcesProperty = JACOCO_MODULES + "." + name + ".sources";
            List<Path> classes = requiredListProperty(configuration, classesProperty, Path.class);
            classes.forEach(path -> validateDirectory(classesProperty, path));
            List<Path> sources = configuration.getList(sourcesProperty, Path.class);
            sources.forEach(path -> validateDirectory(sourcesProperty, path));
            modules.put(name, new JacocoModule(classes, sources));
        }
        return modules;
    }

    private JacocoMergeMode mergeMode(
            Configuration configuration
    ) {
        String value = configuration.get(JACOCO_MERGE, String.class)
                .orElse(defaultConfiguration().get(JACOCO_MERGE, String.class).orElseThrow());
        try {
            return JacocoMergeMode.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new WakamitiException(
                    "Invalid value '{}' for property '{}': expected ALL, HOST or NONE",
                    value,
                    JACOCO_MERGE
            );
        }
    }

    private Path validateDirectory(
            String property,
            Path path
    ) {
        if (!Files.isDirectory(path)) {
            throw new WakamitiException("Property '{}' must be an existing directory: '{}'", property, path);
        }
        return path;
    }

    private List<String> validatedHosts(
            Configuration configuration,
            JacocoMergeMode mergeMode
    ) {
        List<String> hosts = configuration.getList(JACOCO_HOSTS, String.class);
        if (hosts.isEmpty()) {
            throw new WakamitiException("Property '{}' requires at least one host", JACOCO_HOSTS);
        }
        hosts.forEach(this::validateHost);
        if (mergeMode == JacocoMergeMode.HOST) {
            validateUniqueHostNames(hosts);
        }
        return hosts;
    }

    private void validateUniqueHostNames(
            List<String> endpoints
    ) {
        Set<String> hostNames = new HashSet<>();
        for (String endpoint : endpoints) {
            String host = endpoint.substring(0, endpoint.indexOf(':')).toLowerCase(Locale.ROOT);
            if (!hostNames.add(host)) {
                throw new WakamitiException(
                        "Property '{}' requires unique host names when '{}' is HOST",
                        JACOCO_HOSTS,
                        JACOCO_MERGE
                );
            }
        }
    }

    private void validateHost(
            String endpoint
    ) {
        int separator = endpoint == null ? -1 : endpoint.indexOf(':');
        if (separator <= 0 || separator != endpoint.lastIndexOf(':')) {
            throw invalidHost(endpoint);
        }

        String host = endpoint.substring(0, separator);
        String port = endpoint.substring(separator + 1);
        if (!validHost(host) || !PORT_PATTERN.matcher(port).matches()) {
            throw invalidHost(endpoint);
        }

        int portNumber = Integer.parseInt(port);
        if (portNumber < 1 || portNumber > MAX_PORT) {
            throw invalidHost(endpoint);
        }
    }

    private boolean validHost(
            String host
    ) {
        if (host.length() > MAX_HOST_LENGTH) {
            return false;
        }

        String[] labels = DOT_PATTERN.split(host, -1);
        for (String label : labels) {
            if (!HOST_LABEL_PATTERN.matcher(label).matches()) {
                return false;
            }
        }

        return !IPV4_PATTERN.matcher(host).matches()
                || DOT_PATTERN.splitAsStream(host)
                        .mapToInt(Integer::parseInt)
                        .allMatch(octet -> octet <= MAX_IPV4_OCTET);
    }

    private WakamitiException invalidHost(
            String endpoint
    ) {
        return new WakamitiException(
                "Invalid value '{}' for property '{}': expected host:port with port between 1 and 65535",
                endpoint,
                JACOCO_HOSTS
        );
    }

    private <T> List<T> requiredListProperty(
            Configuration config,
            String property,
            Class<T> type
    ) {
        List<T> values = config.getList(property, type);
        if (values.isEmpty()) {
            throw new WakamitiException("Property '{}' is required", property);
        }
        return values;
    }

}
