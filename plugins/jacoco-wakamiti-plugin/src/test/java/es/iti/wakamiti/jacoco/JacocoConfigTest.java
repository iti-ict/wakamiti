/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.jacoco;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import es.iti.wakamiti.api.WakamitiException;
import es.iti.wakamiti.api.imconfig.Configuration;
import es.iti.wakamiti.api.imconfig.Configurer;


public class JacocoConfigTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private static Object getField(
            Object target,
            String name
    ) {
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    public void defaultConfigurationHasExpectedDefaults() {
        JacocoConfig config = new JacocoConfig();
        Configuration defaults = config.defaultConfiguration();

        assertThat(defaults.getList(JacocoConfig.JACOCO_HOSTS, String.class))
                .containsExactly("localhost:6300");
        assertThat(defaults.get(JacocoConfig.JACOCO_RETRIES, String.class)).hasValue("10");
        assertThat(defaults.get(JacocoConfig.JACOCO_OUTPUT, String.class)).hasValue(".");
        assertThat(defaults.get(JacocoConfig.JACOCO_TABWITH, String.class)).hasValue("4");
        assertThat(defaults.get(JacocoConfig.JACOCO_NAME, String.class)).hasValue("JaCoCo Coverage Report");
        assertThat(defaults.get(JacocoConfig.JACOCO_MERGE, String.class)).hasValue("NONE");
    }

    @Test
    public void configureSetsAllKnownPropertiesAndRequiresClasses() throws IOException {
        JacocoConfig config = new JacocoConfig();
        JacocoReporter reporter = new JacocoReporter();

        Path output = temporaryFolder.newFolder("out").toPath();
        Path xml = temporaryFolder.newFolder("xml").toPath();
        Path csv = temporaryFolder.newFolder("csv").toPath();
        Path html = temporaryFolder.newFolder("html").toPath();
        List<Path> classes = List.of(
                temporaryFolder.newFolder("classes").toPath(),
                temporaryFolder.newFolder("generated-classes").toPath()
        );
        List<Path> sources = List.of(Path.of("src/main/java"));

        Configuration cfg = Configuration.factory().fromMap(Map.ofEntries(
                Map.entry(JacocoConfig.JACOCO_HOSTS, List.of("127.0.0.1:1234", "jacoco-agent:6300")),
                Map.entry(JacocoConfig.JACOCO_RETRIES, "3"),
                Map.entry(JacocoConfig.JACOCO_OUTPUT, output.toString()),
                Map.entry(JacocoConfig.JACOCO_XML, xml.toString()),
                Map.entry(JacocoConfig.JACOCO_CSV, csv.toString()),
                Map.entry(JacocoConfig.JACOCO_HTML, html.toString()),
                Map.entry(JacocoConfig.JACOCO_CLASSES, classes.stream().map(Path::toString).toList()),
                Map.entry(JacocoConfig.JACOCO_SOURCES, "src/main/java"),
                Map.entry(JacocoConfig.JACOCO_TABWITH, "2"),
                Map.entry(JacocoConfig.JACOCO_NAME, "My Report"),
                Map.entry(JacocoConfig.JACOCO_MERGE, "host")
        ));

        config.configurer().configure(reporter, cfg);

        assertThat(getField(reporter, "hosts"))
                .isEqualTo(List.of("127.0.0.1:1234", "jacoco-agent:6300"));
        assertThat(getField(reporter, "retries")).isEqualTo(3);
        assertThat(getField(reporter, "output")).isEqualTo(output);
        assertThat(getField(reporter, "xml")).isEqualTo(xml);
        assertThat(getField(reporter, "csv")).isEqualTo(csv);
        assertThat(getField(reporter, "html")).isEqualTo(html);
        assertThat(getField(reporter, "classes")).isEqualTo(classes);
        assertThat(getField(reporter, "sources")).isEqualTo(sources);
        assertThat(getField(reporter, "tabwidth")).isEqualTo(2);
        assertThat(getField(reporter, "name")).isEqualTo("My Report");
        assertThat(getField(reporter, "mergeMode")).isEqualTo(JacocoMergeMode.HOST);
    }

    @Test
    public void configureAcceptsCaseInsensitiveMergeModes() throws IOException {
        Path classes = classesDirectory();
        for (String value : List.of("all", "HOST", "none")) {
            Configuration cfg = Configuration.factory().fromMap(Map.of(
                    JacocoConfig.JACOCO_HOSTS, "localhost:6300",
                    JacocoConfig.JACOCO_CLASSES, classes.toString(),
                    JacocoConfig.JACOCO_MERGE, value
            ));
            JacocoReporter reporter = new JacocoReporter();

            new JacocoConfig().configurer().configure(reporter, cfg);

            assertThat(getField(reporter, "mergeMode")).isEqualTo(JacocoMergeMode.valueOf(value.toUpperCase()));
        }
    }

    @Test
    public void configureRejectsBooleanAndUnknownMergeModes() throws IOException {
        Path classes = classesDirectory();
        for (String value : List.of("true", "false", "scenario")) {
            Configuration cfg = Configuration.factory().fromMap(Map.of(
                    JacocoConfig.JACOCO_HOSTS, "localhost:6300",
                    JacocoConfig.JACOCO_CLASSES, classes.toString(),
                    JacocoConfig.JACOCO_MERGE, value
            ));

            assertThatThrownBy(() -> new JacocoConfig().configurer().configure(new JacocoReporter(), cfg))
                    .isInstanceOf(WakamitiException.class)
                    .hasMessageContaining(JacocoConfig.JACOCO_MERGE)
                    .hasMessageContaining("ALL, HOST or NONE");
        }
    }

    @Test
    public void configureRejectsBooleanMergeMode() throws IOException {
        Configuration cfg = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, "localhost:6300",
                JacocoConfig.JACOCO_CLASSES, classesDirectory().toString(),
                JacocoConfig.JACOCO_MERGE, true
        ));

        assertThatThrownBy(() -> new JacocoConfig().configurer().configure(new JacocoReporter(), cfg))
                .isInstanceOf(WakamitiException.class)
                .hasMessageContaining(JacocoConfig.JACOCO_MERGE)
                .hasMessageContaining("ALL, HOST or NONE");
    }

    @Test
    public void configureRejectsDuplicateHostNamesInHostMode() throws IOException {
        Configuration cfg = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, List.of("agent:6300", "AGENT:6301"),
                JacocoConfig.JACOCO_CLASSES, classesDirectory().toString(),
                JacocoConfig.JACOCO_MERGE, "HOST"
        ));

        assertThatThrownBy(() -> new JacocoConfig().configurer().configure(new JacocoReporter(), cfg))
                .isInstanceOf(WakamitiException.class)
                .hasMessageContaining(JacocoConfig.JACOCO_HOSTS)
                .hasMessageContaining("unique host names");
    }

    @Test
    public void configureThrowsWhenRequiredClassesMissing() {
        JacocoConfig config = new JacocoConfig();
        JacocoReporter reporter = new JacocoReporter();

        // Intentionally omit JACOCO_CLASSES
        Map<String, Object> map = Map.of(JacocoConfig.JACOCO_HOSTS, "localhost:6300");
        Configuration cfg = Configuration.factory().fromMap(map);
        Configurer<JacocoReporter> configurer = config.configurer();

        assertThatThrownBy(() -> configurer.configure(reporter, cfg))
                .isInstanceOf(WakamitiException.class)
                .hasMessageContaining("Property '" + JacocoConfig.JACOCO_CLASSES + "' is required");
    }

    @Test
    public void configureThrowsWhenClassesAreEmpty() {
        Configuration cfg = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, "localhost:6300",
                JacocoConfig.JACOCO_CLASSES, List.of()
        ));
        JacocoConfig config = new JacocoConfig();
        JacocoReporter reporter = new JacocoReporter();
        Configurer<JacocoReporter> configurer = config.configurer();

        assertThatThrownBy(() -> configurer.configure(reporter, cfg))
                .isInstanceOf(WakamitiException.class)
                .hasMessageContaining("Property '" + JacocoConfig.JACOCO_CLASSES + "' is required");
    }

    @Test
    public void configureThrowsWhenHostsAreEmpty() throws IOException {
        Configuration cfg = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, List.of(),
                JacocoConfig.JACOCO_CLASSES, classesDirectory().toString()
        ));
        JacocoConfig config = new JacocoConfig();
        JacocoReporter reporter = new JacocoReporter();
        Configurer<JacocoReporter> configurer = config.configurer();

        assertThatThrownBy(() -> configurer.configure(reporter, cfg))
                .isInstanceOf(WakamitiException.class)
                .hasMessageContaining("requires at least one host");
    }

    @Test
    public void configureRejectsInvalidHosts() throws IOException {
        List<String> invalidHosts = List.of(
                "localhost", ":6300", "localhost:", "localhost:port",
                "localhost:0", "localhost:65536", "localhost:6300:extra",
                "local host:6300", "[::1]:6300", "-host:6300", "256.10.10.10:6300"
        );
        Path classes = classesDirectory();

        for (String invalidHost : invalidHosts) {
            Configuration cfg = Configuration.factory().fromMap(Map.of(
                    JacocoConfig.JACOCO_HOSTS, invalidHost,
                    JacocoConfig.JACOCO_CLASSES, classes.toString()
            ));
            JacocoConfig config = new JacocoConfig();
            JacocoReporter reporter = new JacocoReporter();
            Configurer<JacocoReporter> configurer = config.configurer();

            assertThatThrownBy(() -> configurer.configure(reporter, cfg))
                    .as("Host %s should be rejected", invalidHost)
                    .isInstanceOf(WakamitiException.class)
                    .hasMessageContaining(JacocoConfig.JACOCO_HOSTS)
                    .hasMessageContaining("host:port");
        }
    }

    @Test
    public void configureAcceptsBoundaryPortsAndDnsOrIpv4Hosts() throws IOException {
        Path classes = classesDirectory();
        Configuration cfg = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, List.of("localhost:1", "agent.example.org:65535", "10.0.0.1:6300"),
                JacocoConfig.JACOCO_CLASSES, classes.toString()
        ));
        JacocoReporter reporter = new JacocoReporter();

        new JacocoConfig().configurer().configure(reporter, cfg);

        assertThat(getField(reporter, "hosts")).isEqualTo(
                List.of("localhost:1", "agent.example.org:65535", "10.0.0.1:6300")
        );
        assertThat(getField(reporter, "classes")).isEqualTo(List.of(classes));
    }

    @Test
    public void configureAcceptsMaximumLengthDnsHostAndRejectsLongerHost() throws IOException {
        String label = "a".repeat(63);
        String maximumLengthHost = String.join(".", label, label, label, "a".repeat(61));
        String tooLongHost = maximumLengthHost + "a";
        Path classes = classesDirectory();

        Configuration validConfiguration = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, maximumLengthHost + ":6300",
                JacocoConfig.JACOCO_CLASSES, classes.toString()
        ));
        new JacocoConfig().configurer().configure(new JacocoReporter(), validConfiguration);

        Configuration invalidConfiguration = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, tooLongHost + ":6300",
                JacocoConfig.JACOCO_CLASSES, classes.toString()
        ));
        JacocoConfig config = new JacocoConfig();
        JacocoReporter reporter = new JacocoReporter();
        Configurer<JacocoReporter> configurer = config.configurer();
        assertThatThrownBy(() -> configurer.configure(reporter, invalidConfiguration))
                .isInstanceOf(WakamitiException.class)
                .hasMessageContaining(JacocoConfig.JACOCO_HOSTS);
    }

    @Test
    public void configureAcceptsOutputPathsBeforeTheyExist() throws IOException {
        Path root = temporaryFolder.getRoot().toPath();
        Path output = root.resolve("out");
        Path xml = root.resolve("xml");
        Path csv = root.resolve("csv");
        Path html = root.resolve("html");
        JacocoReporter reporter = new JacocoReporter();
        Configuration cfg = Configuration.factory().fromMap(Map.ofEntries(
                Map.entry(JacocoConfig.JACOCO_HOSTS, "localhost:6300"),
                Map.entry(JacocoConfig.JACOCO_CLASSES, classesDirectory().toString()),
                Map.entry(JacocoConfig.JACOCO_OUTPUT, output.toString()),
                Map.entry(JacocoConfig.JACOCO_XML, xml.toString()),
                Map.entry(JacocoConfig.JACOCO_CSV, csv.toString()),
                Map.entry(JacocoConfig.JACOCO_HTML, html.toString())
        ));

        new JacocoConfig().configurer().configure(reporter, cfg);

        assertThat(output).doesNotExist();
        assertThat(xml).doesNotExist();
        assertThat(csv).doesNotExist();
        assertThat(html).doesNotExist();
        assertThat(getField(reporter, "output")).isEqualTo(output);
        assertThat(getField(reporter, "xml")).isEqualTo(xml);
        assertThat(getField(reporter, "csv")).isEqualTo(csv);
        assertThat(getField(reporter, "html")).isEqualTo(html);
        assertThat(getField(reporter, "mergeMode")).isEqualTo(JacocoMergeMode.NONE);
    }

    @Test
    public void configureRejectsMissingOrNonDirectoryClassRoots() throws IOException {
        Path validClasses = classesDirectory();
        List<Path> invalidClasses = List.of(
                temporaryFolder.getRoot().toPath().resolve("missing-classes"),
                temporaryFolder.newFile("classes-file").toPath()
        );

        for (Path invalidClassesRoot : invalidClasses) {
            Configuration cfg = Configuration.factory().fromMap(Map.of(
                    JacocoConfig.JACOCO_HOSTS, "localhost:6300",
                    JacocoConfig.JACOCO_CLASSES, List.of(validClasses.toString(), invalidClassesRoot.toString())
            ));
            JacocoConfig config = new JacocoConfig();
            JacocoReporter reporter = new JacocoReporter();
            Configurer<JacocoReporter> configurer = config.configurer();

            assertThatThrownBy(() -> configurer.configure(reporter, cfg))
                    .isInstanceOf(WakamitiException.class)
                    .hasMessageContaining(JacocoConfig.JACOCO_CLASSES)
                    .hasMessageContaining(invalidClassesRoot.toString())
                    .hasMessageContaining("existing directory");
        }
    }

    @Test
    public void configureReadsModulesWithListAndScalarValuesPreservingOrder() throws IOException {
        Path apiClasses = temporaryFolder.newFolder("api-classes").toPath();
        Path apiGenerated = temporaryFolder.newFolder("api-generated").toPath();
        Path apiSources = temporaryFolder.newFolder("api-sources").toPath();
        Path coreClasses = temporaryFolder.newFolder("core-classes").toPath();
        Path coreSources = temporaryFolder.newFolder("core-sources").toPath();
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put(JacocoConfig.JACOCO_HOSTS, "localhost:6300");
        properties.put(JacocoConfig.JACOCO_MODULES + ".api.classes",
                List.of(apiClasses.toString(), apiGenerated.toString()));
        properties.put(JacocoConfig.JACOCO_MODULES + ".api.sources", List.of(apiSources.toString()));
        properties.put(JacocoConfig.JACOCO_MODULES + ".core.classes", coreClasses.toString());
        properties.put(JacocoConfig.JACOCO_MODULES + ".core.sources", coreSources.toString());
        JacocoReporter reporter = new JacocoReporter();

        new JacocoConfig().configurer().configure(reporter, Configuration.factory().fromMap(properties));

        assertThat(modulesOf(reporter)).containsExactly(
                Map.entry("api", new JacocoModule(List.of(apiClasses, apiGenerated), List.of(apiSources))),
                Map.entry("core", new JacocoModule(List.of(coreClasses), List.of(coreSources)))
        );
    }

    @Test
    public void configureAcceptsModulesWithoutSources() throws IOException {
        Path apiClasses = temporaryFolder.newFolder("api-classes").toPath();
        Configuration cfg = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, "localhost:6300",
                JacocoConfig.JACOCO_MODULES + ".api.classes", apiClasses.toString()
        ));
        JacocoReporter reporter = new JacocoReporter();

        new JacocoConfig().configurer().configure(reporter, cfg);

        assertThat(modulesOf(reporter)).containsExactly(
                Map.entry("api", new JacocoModule(List.of(apiClasses), List.of()))
        );
    }

    @Test
    public void configureWithoutModulesKeepsSingleBundleBehaviour() throws IOException {
        Path classes = classesDirectory();
        Configuration cfg = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, "localhost:6300",
                JacocoConfig.JACOCO_CLASSES, classes.toString()
        ));
        JacocoReporter reporter = new JacocoReporter();

        new JacocoConfig().configurer().configure(reporter, cfg);

        assertThat(getField(reporter, "classes")).isEqualTo(List.of(classes));
        assertThat(modulesOf(reporter)).isNullOrEmpty();
    }

    @Test
    public void configureRejectsModulesCombinedWithRootClasses() throws IOException {
        Configuration cfg = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, "localhost:6300",
                JacocoConfig.JACOCO_CLASSES, classesDirectory().toString(),
                JacocoConfig.JACOCO_MODULES + ".api.classes", temporaryFolder.newFolder("api-classes").toString()
        ));
        Configurer<JacocoReporter> configurer = new JacocoConfig().configurer();
        JacocoReporter reporter = new JacocoReporter();

        assertThatThrownBy(() -> configurer.configure(reporter, cfg))
                .isInstanceOf(WakamitiException.class)
                .hasMessageContaining(JacocoConfig.JACOCO_MODULES)
                .hasMessageContaining(JacocoConfig.JACOCO_CLASSES)
                .hasMessageContaining("mutually exclusive");
    }

    @Test
    public void configureRejectsModulesCombinedWithRootSources() throws IOException {
        Configuration cfg = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, "localhost:6300",
                JacocoConfig.JACOCO_SOURCES, temporaryFolder.newFolder("sources").toString(),
                JacocoConfig.JACOCO_MODULES + ".api.classes", temporaryFolder.newFolder("api-classes").toString()
        ));
        Configurer<JacocoReporter> configurer = new JacocoConfig().configurer();
        JacocoReporter reporter = new JacocoReporter();

        assertThatThrownBy(() -> configurer.configure(reporter, cfg))
                .isInstanceOf(WakamitiException.class)
                .hasMessageContaining(JacocoConfig.JACOCO_MODULES)
                .hasMessageContaining(JacocoConfig.JACOCO_SOURCES)
                .hasMessageContaining("mutually exclusive");
    }

    @Test
    public void configureRejectsModuleWithoutClasses() throws IOException {
        Configuration cfg = Configuration.factory().fromMap(Map.of(
                JacocoConfig.JACOCO_HOSTS, "localhost:6300",
                JacocoConfig.JACOCO_MODULES + ".api.sources", temporaryFolder.newFolder("api-sources").toString()
        ));
        Configurer<JacocoReporter> configurer = new JacocoConfig().configurer();
        JacocoReporter reporter = new JacocoReporter();

        assertThatThrownBy(() -> configurer.configure(reporter, cfg))
                .isInstanceOf(WakamitiException.class)
                .hasMessageContaining(JacocoConfig.JACOCO_MODULES + ".api.classes")
                .hasMessageContaining("is required");
    }

    @Test
    public void configureRejectsMissingModuleDirectories() throws IOException {
        Path validClasses = temporaryFolder.newFolder("api-classes").toPath();
        Path missing = temporaryFolder.getRoot().toPath().resolve("missing");

        for (String property : List.of("classes", "sources")) {
            Map<String, Object> properties = new LinkedHashMap<>();
            properties.put(JacocoConfig.JACOCO_HOSTS, "localhost:6300");
            properties.put(JacocoConfig.JACOCO_MODULES + ".api.classes",
                    property.equals("classes") ? missing.toString() : validClasses.toString());
            if (property.equals("sources")) {
                properties.put(JacocoConfig.JACOCO_MODULES + ".api.sources", missing.toString());
            }
            Configuration cfg = Configuration.factory().fromMap(properties);
            Configurer<JacocoReporter> configurer = new JacocoConfig().configurer();
            JacocoReporter reporter = new JacocoReporter();

            assertThatThrownBy(() -> configurer.configure(reporter, cfg))
                    .isInstanceOf(WakamitiException.class)
                    .hasMessageContaining(JacocoConfig.JACOCO_MODULES + ".api." + property)
                    .hasMessageContaining(missing.toString())
                    .hasMessageContaining("existing directory");
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, JacocoModule> modulesOf(
            JacocoReporter reporter
    ) {
        return (Map<String, JacocoModule>) getField(reporter, "modules");
    }

    private Path classesDirectory() throws IOException {
        return temporaryFolder.newFolder("classes").toPath();
    }

}
