/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.jacoco;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.io.FileUtils;
import org.jacoco.core.analysis.Analyzer;
import org.jacoco.core.analysis.IBundleCoverage;
import org.jacoco.core.data.ExecutionData;
import org.jacoco.core.data.ExecutionDataStore;
import org.jacoco.core.data.SessionInfoStore;
import org.jacoco.core.tools.ExecDumpClient;
import org.jacoco.core.tools.ExecFileLoader;
import org.jacoco.report.ISourceFileLocator;
import org.junit.After;
import org.junit.Test;
import org.slf4j.Logger;

import es.iti.wakamiti.api.WakamitiException;
import es.iti.wakamiti.api.event.Event;
import es.iti.wakamiti.api.plan.NodeType;
import es.iti.wakamiti.api.plan.PlanNodeSnapshot;
import es.iti.wakamiti.api.plan.Result;
import es.iti.wakamiti.api.util.WakamitiLogger;


public class JacocoReporterTest {

    private static final Logger LOGGER = WakamitiLogger.forClass(JacocoReporter.class);

    private final List<Path> temporaries = new ArrayList<>();

    @After
    public void clean() {
        temporaries.forEach(p -> {
            try {
                if (Files.isDirectory(p)) {
                    FileUtils.cleanDirectory(p.toFile());
                }
                Files.deleteIfExists(p);
            } catch (IOException e) {
                LOGGER.warn("Cannot delete file '{}'", p, e);
            }
        });
        temporaries.clear();
    }

    @Test
    public void acceptTypeRecognizesExpectedEventsOnly() {
        JacocoReporter reporter = new JacocoReporter();
        assertThat(reporter.acceptType(Event.NODE_RUN_FINISHED)).isTrue();
        assertThat(reporter.acceptType(Event.AFTER_WRITE_OUTPUT_FILES)).isTrue();

        // Some negative checks
        assertThat(reporter.acceptType(Event.NODE_RUN_STARTED)).isFalse();
        assertThat(reporter.acceptType(Event.PLAN_RUN_STARTED)).isFalse();
        assertThat(reporter.acceptType("SOME_UNKNOWN_EVENT")).isFalse();
    }

    @Test
    public void eventReceivedDoesNothingWhenDataIsNull() {
        assertThatNoException().isThrownBy(() -> LOGGER.info("OK"));
        JacocoReporter reporter = new JacocoReporter();
        // Should not throw on null data

        reporter.eventReceived(new Event(Event.NODE_RUN_FINISHED, Instant.now(), null));
    }

    @Test
    public void eventWithTestCaseDumpsAndMergesAllHostsWhenNoXmlOrCsv() throws Exception {
        // Arrange reporter
        JacocoReporter reporter = new JacocoReporter();
        reporter.setHosts(List.of("localhost:6300", "jacoco-agent:6301"));
        reporter.setRetries(5);
        Path out = Files.createTempDirectory("jacoco-out");
        temporaries.add(out);
        reporter.setOutput(out);
        reporter.setClasses(List.of(Files.createTempDirectory("classes")));
        reporter.setSources(List.of(Files.createTempDirectory("sources")));
        reporter.setName("Report");
        reporter.setMergeMode(JacocoMergeMode.ALL);

        // Create mocks
        ExecDumpClient dumpClient = mock(ExecDumpClient.class);
        ExecFileLoader firstDumpLoader = executionDataLoader(
                new ExecutionData(1L, "covered/First", new boolean[]{true}),
                new ExecutionData(2L, "uncovered/First", new boolean[]{false})
        );
        ExecFileLoader secondDumpLoader = executionDataLoader(
                new ExecutionData(3L, "covered/Second", new boolean[]{true}),
                new ExecutionData(4L, "uncovered/Second", new boolean[]{false})
        );
        when(dumpClient.dump(anyString(), anyInt())).thenReturn(firstDumpLoader, secondDumpLoader);

        // Inject mock dump client
        setPrivate(reporter, "dumpClient", dumpClient);

        // Prepare event data
        PlanNodeSnapshot snapshot = mock(PlanNodeSnapshot.class);
        when(snapshot.getNodeType()).thenReturn(NodeType.TEST_CASE);
        when(snapshot.getId()).thenReturn("TC-1");

        // Act
        reporter.eventReceived(new Event(Event.NODE_RUN_FINISHED, Instant.now(), snapshot));

        // Assert dump interactions
        verify(dumpClient).setReset(true);
        verify(dumpClient).setRetryCount(5);
        verify(dumpClient).dump("localhost", 6300);
        verify(dumpClient).dump("jacoco-agent", 6301);
        assertThat(executionDataNames(Path.of(out + ".exec").toFile()))
                .containsExactlyInAnyOrder("covered/First", "covered/Second");
        // The report loader is only needed when final reports are generated.
        Object fileLoaderField = getPrivate(reporter, "fileLoader");
        assertThat(fileLoaderField).isNull();
        assertThat(Path.of(out + ".exec")).exists();
    }

    @Test
    public void eventWithLifecycleHooksDumpsExecutedHooksInAggregateModes() throws Exception {
        JacocoReporter reporter = new JacocoReporter();
        reporter.setHosts(List.of("localhost:6300"));
        Path output = Files.createTempDirectory("jacoco-hooks");
        temporaries.add(output);
        reporter.setOutput(output);
        reporter.setMergeMode(JacocoMergeMode.ALL);

        ExecDumpClient dumpClient = mock(ExecDumpClient.class);
        when(dumpClient.dump(anyString(), anyInt())).thenReturn(mock(ExecFileLoader.class));
        setPrivate(reporter, "dumpClient", dumpClient);

        reporter.eventReceived(hookEvent("#setup", Result.PASSED));
        reporter.eventReceived(hookEvent("#teardown", Result.ERROR));
        reporter.eventReceived(hookEvent("#ignored", Result.SKIPPED));

        verify(dumpClient, times(2)).dump("localhost", 6300);
    }

    @Test
    public void noneModeDoesNotDumpLifecycleHooks() throws Exception {
        JacocoReporter reporter = new JacocoReporter();
        reporter.setHosts(List.of("localhost:6300"));
        Path output = Files.createTempDirectory("jacoco-hooks-none");
        temporaries.add(output);
        reporter.setOutput(output);
        reporter.setMergeMode(JacocoMergeMode.NONE);

        ExecDumpClient dumpClient = mock(ExecDumpClient.class);
        setPrivate(reporter, "dumpClient", dumpClient);

        reporter.eventReceived(hookEvent("#setup", Result.PASSED));

        verifyNoInteractions(dumpClient);
    }

    @Test
    public void eventWithTestCaseAndXmlProducesFinalAggregateXml() throws Exception {
        // Arrange temporary filesystem
        Path reportsParent = Files.createTempDirectory("jacoco-reports");
        Path out = reportsParent.resolve("out");
        Path xml = reportsParent.resolve("xml");
        Path classes = Files.createTempDirectory("jacoco-classes");
        Path generatedClasses = Files.createTempDirectory("jacoco-generated-classes");
        Path sources = Files.createTempDirectory("jacoco-sources");
        copyClass(classes, JacocoReporter.class);
        copyClass(generatedClasses, JacocoConfig.class);
        temporaries.addAll(List.of(reportsParent, out, xml, classes, generatedClasses, sources));

        // Reporter with configuration
        JacocoReporter reporter = new JacocoReporter();
        reporter.setHosts(List.of("127.0.0.1:6300"));
        reporter.setRetries(1);
        reporter.setOutput(out);
        reporter.setXml(xml);
        reporter.setClasses(List.of(classes, generatedClasses));
        reporter.setSources(List.of(sources));
        reporter.setTabwidth(4);
        reporter.setName("Report");

        // Mock dump client with empty execution data
        ExecDumpClient dumpClient = mock(ExecDumpClient.class);
        ExecFileLoader dumpLoader = new ExecFileLoader();
        when(dumpClient.dump(anyString(), anyInt())).thenReturn(dumpLoader);
        setPrivate(reporter, "dumpClient", dumpClient);

        // Mock fileLoader used by final report generation
        ExecFileLoader fileLoader = mock(ExecFileLoader.class);
        doNothing().when(fileLoader).load(any(File.class));
        when(fileLoader.getExecutionDataStore()).thenReturn(new ExecutionDataStore());
        when(fileLoader.getSessionInfoStore()).thenReturn(new SessionInfoStore());
        setPrivate(reporter, "fileLoader", fileLoader);

        // Event data
        PlanNodeSnapshot snapshot = mock(PlanNodeSnapshot.class);
        when(snapshot.getNodeType()).thenReturn(NodeType.TEST_CASE);
        when(snapshot.getId()).thenReturn("TC-2");

        // Act
        reporter.eventReceived(new Event(Event.NODE_RUN_FINISHED, Instant.now(), snapshot));

        // Assert that per-scenario execution data was loaded
        File expectedExec = out.resolve("TC-2.exec").toFile();
        verify(fileLoader).load(expectedExec);
        // And XML output was created
        Path producedXml = xml.resolve("TC-2.xml");
        assertThat(out).isDirectory();
        assertThat(xml).isDirectory();
        assertThat(Files.exists(producedXml)).isTrue();
        assertThat(Files.readString(producedXml))
                .doesNotContain("es/iti/wakamiti/jacoco/JacocoReporter", "es/iti/wakamiti/jacoco/JacocoConfig");
    }

    @Test
    public void noneModeGeneratesFinalHtmlFromScenarioExecutionData() throws Exception {
        Path reportsParent = Files.createTempDirectory("jacoco-none-reports");
        Path output = reportsParent.resolve("out");
        Path html = reportsParent.resolve("html");
        Path classes = Files.createTempDirectory("jacoco-none-classes");
        copyClass(classes, JacocoReporter.class);
        temporaries.addAll(List.of(reportsParent, output, html, classes));

        JacocoReporter reporter = new JacocoReporter();
        reporter.setHosts(List.of("localhost:6300"));
        reporter.setMergeMode(JacocoMergeMode.NONE);
        reporter.setOutput(output);
        reporter.setHtml(html);
        reporter.setClasses(List.of(classes));
        reporter.setSources(List.of());
        reporter.setTabwidth(4);
        reporter.setName("Report");

        ExecDumpClient dumpClient = mock(ExecDumpClient.class);
        when(dumpClient.dump(anyString(), anyInt())).thenReturn(new ExecFileLoader());
        setPrivate(reporter, "dumpClient", dumpClient);

        reporter.eventReceived(testCaseEvent("first"));
        reporter.eventReceived(testCaseEvent("second"));
        reporter.eventReceived(new Event(Event.AFTER_WRITE_OUTPUT_FILES, Instant.now(), null));

        assertThat(output.resolve("first.exec")).exists();
        assertThat(output.resolve("second.exec")).exists();
        assertThat(html.resolve("index.html")).exists();
    }

    @Test
    public void mergeGeneratesOnlyAggregateReportsAndIncludesLifecycleHooks() throws Exception {
        Path reportsParent = Files.createTempDirectory("jacoco-merged-reports");
        Path out = reportsParent.resolve("out");
        Path xml = reportsParent.resolve("xml");
        Path csv = reportsParent.resolve("csv");
        Path html = reportsParent.resolve("html");
        Path classes = Files.createTempDirectory("jacoco-merged-classes");
        Path aggregateExec = Path.of(out + ".exec");
        Path aggregateXml = Path.of(xml + ".xml");
        Path aggregateCsv = Path.of(csv + ".csv");
        temporaries.addAll(List.of(
                reportsParent, out, xml, csv, html, classes, aggregateExec, aggregateXml, aggregateCsv
        ));
        Files.writeString(aggregateExec, "stale execution data");

        JacocoReporter reporter = new JacocoReporter();
        reporter.setHosts(List.of("first:6300", "second:6301"));
        reporter.setOutput(out);
        reporter.setXml(xml);
        reporter.setCsv(csv);
        reporter.setHtml(html);
        reporter.setClasses(List.of(classes));
        reporter.setSources(List.of());
        reporter.setTabwidth(4);
        reporter.setName("Report");
        reporter.setMergeMode(JacocoMergeMode.ALL);

        ExecDumpClient dumpClient = mock(ExecDumpClient.class);
        when(dumpClient.dump(anyString(), anyInt())).thenAnswer(invocation -> new ExecFileLoader());
        setPrivate(reporter, "dumpClient", dumpClient);

        reporter.eventReceived(hookEvent("#setup", Result.PASSED));
        PlanNodeSnapshot snapshot = mock(PlanNodeSnapshot.class);
        when(snapshot.getNodeType()).thenReturn(NodeType.TEST_CASE);
        when(snapshot.getId()).thenReturn("ID-Scenario");
        reporter.eventReceived(new Event(Event.NODE_RUN_FINISHED, Instant.now(), snapshot));

        assertThat(out.resolve("ID-Scenario.exec")).doesNotExist();
        assertThat(xml.resolve("ID-Scenario.xml")).doesNotExist();
        assertThat(csv.resolve("ID-Scenario.csv")).doesNotExist();
        assertThat(out.resolve("#setup.exec")).doesNotExist();
        assertThat(xml.resolve("#setup.xml")).doesNotExist();
        assertThat(csv.resolve("#setup.csv")).doesNotExist();
        assertThat(aggregateExec).exists();
        verify(dumpClient, times(2)).dump("first", 6300);
        verify(dumpClient, times(2)).dump("second", 6301);

        reporter.eventReceived(new Event(Event.AFTER_WRITE_OUTPUT_FILES, Instant.now(), null));

        assertThat(aggregateXml).exists();
        assertThat(aggregateCsv).exists();
        assertThat(csv).doesNotExist();
        assertThat(html).isDirectory();
        assertThat(html.resolve("index.html")).exists();
    }

    @Test
    public void hostModeGeneratesSeparateAggregateReportsForEachHost() throws Exception {
        Path reportsParent = Files.createTempDirectory("jacoco-host-reports");
        Path out = reportsParent.resolve("out");
        Path xml = reportsParent.resolve("xml");
        Path csv = reportsParent.resolve("csv");
        Path html = reportsParent.resolve("html");
        Path classes = Files.createTempDirectory("jacoco-host-classes");
        copyClass(classes, JacocoReporter.class);
        copyClass(classes, JacocoConfig.class);
        temporaries.addAll(List.of(reportsParent, out, xml, csv, html, classes));

        JacocoReporter reporter = new JacocoReporter();
        reporter.setHosts(List.of("first:6300", "second:6301"));
        reporter.setMergeMode(JacocoMergeMode.HOST);
        reporter.setOutput(out);
        reporter.setXml(xml);
        reporter.setCsv(csv);
        reporter.setHtml(html);
        reporter.setClasses(List.of(classes));
        reporter.setSources(List.of());
        reporter.setTabwidth(4);
        reporter.setName("Report");

        ExecDumpClient dumpClient = mock(ExecDumpClient.class);
        ExecFileLoader first = executionDataLoader(new ExecutionData(1L, "first/Covered", new boolean[]{true}));
        ExecFileLoader second = executionDataLoader(new ExecutionData(2L, "second/Covered", new boolean[]{true}));
        when(dumpClient.dump(anyString(), anyInt())).thenReturn(first, second);
        setPrivate(reporter, "dumpClient", dumpClient);

        reporter.eventReceived(testCaseEvent("ID-Scenario"));
        reporter.eventReceived(new Event(Event.AFTER_WRITE_OUTPUT_FILES, Instant.now(), null));

        assertThat(executionDataNames(Path.of(out + "-first.exec").toFile())).containsExactly("first/Covered");
        assertThat(executionDataNames(Path.of(out + "-second.exec").toFile())).containsExactly("second/Covered");
        assertThat(Path.of(xml + "-first.xml")).exists();
        assertThat(Path.of(xml + "-second.xml")).exists();
        assertThat(Path.of(csv + "-first.csv")).exists();
        assertThat(Path.of(csv + "-second.csv")).exists();
        assertThat(Path.of(html + "-first/index.html")).exists();
        assertThat(Path.of(html + "-second/index.html")).exists();
        assertThat(Files.readString(Path.of(xml + "-first.xml")))
                .doesNotContain("es/iti/wakamiti/jacoco/JacocoReporter", "es/iti/wakamiti/jacoco/JacocoConfig");
    }

    @Test
    public void lifecycleHooksOnlyWriteToTheAggregateWhenMergeIsEnabled() throws Exception {
        JacocoReporter reporter = new JacocoReporter();
        reporter.setHosts(List.of("localhost:6300"));
        Path output = Files.createTempDirectory("jacoco-hooks-aggregate");
        Path aggregate = Path.of(output.toString() + ".exec");
        temporaries.addAll(List.of(output, aggregate));
        reporter.setOutput(output);
        reporter.setMergeMode(JacocoMergeMode.ALL);

        ExecDumpClient dumpClient = mock(ExecDumpClient.class);
        ExecFileLoader dumpLoader = mock(ExecFileLoader.class);
        when(dumpClient.dump(anyString(), anyInt())).thenReturn(dumpLoader);
        setPrivate(reporter, "dumpClient", dumpClient);

        reporter.eventReceived(hookEvent("#setup-1", Result.PASSED));
        reporter.eventReceived(hookEvent("#setup-2", Result.PASSED));

        verify(dumpLoader).save(aggregate.toFile(), false);
        verify(dumpLoader).save(aggregate.toFile(), true);
        verify(dumpLoader, never()).save(argThat(file -> file.getName().equals("#setup-1.exec")), anyBoolean());
        verify(dumpLoader, never()).save(argThat(file -> file.getName().equals("#setup-2.exec")), anyBoolean());
    }

    @Test
    public void dumpAttemptsEveryHostBeforeReportingFailures() throws Exception {
        JacocoReporter reporter = new JacocoReporter();
        reporter.setHosts(List.of("unavailable:6300", "available:6301", "also-unavailable:6302"));
        reporter.setRetries(2);
        Path out = Files.createTempDirectory("jacoco-failures");
        temporaries.add(out);
        reporter.setOutput(out);

        ExecDumpClient dumpClient = mock(ExecDumpClient.class);
        ExecFileLoader successfulLoader = new ExecFileLoader();
        when(dumpClient.dump("unavailable", 6300)).thenThrow(new IOException("first failure"));
        when(dumpClient.dump("available", 6301)).thenReturn(successfulLoader);
        when(dumpClient.dump("also-unavailable", 6302)).thenThrow(new IOException("last failure"));
        setPrivate(reporter, "dumpClient", dumpClient);

        PlanNodeSnapshot snapshot = mock(PlanNodeSnapshot.class);
        when(snapshot.getNodeType()).thenReturn(NodeType.TEST_CASE);
        when(snapshot.getId()).thenReturn("TC-errors");

        assertThatThrownBy(() -> reporter.eventReceived(
                new Event(Event.NODE_RUN_FINISHED, Instant.now(), snapshot)))
                .isInstanceOf(WakamitiException.class)
                .hasMessageContaining("TC-errors")
                .hasMessageContaining("2 endpoint(s)")
                .satisfies(exception -> {
                    assertThat(exception.getCause()).hasMessageContaining("unavailable:6300");
                    assertThat(exception.getSuppressed()).hasSize(1);
                    assertThat(exception.getSuppressed()[0]).hasMessageContaining("also-unavailable:6302");
                });

        verify(dumpClient).dump("unavailable", 6300);
        verify(dumpClient).dump("available", 6301);
        verify(dumpClient).dump("also-unavailable", 6302);
        assertThat(out.resolve("TC-errors.exec")).exists();
    }

    @Test
    public void scenarioReportsExcludeUncoveredClassesButAggregateReportsRetainThem() throws Exception {
        JacocoReporter reporter = new JacocoReporter();
        Path classes = Files.createTempDirectory("jacoco-filtered-classes");
        temporaries.add(classes);
        copyClass(classes, JacocoReporter.class);
        reporter.setClasses(List.of(classes));

        java.lang.reflect.Method analyze = JacocoReporter.class.getDeclaredMethod(
                "analyze", String.class, ExecutionDataStore.class, boolean.class, boolean.class
        );
        analyze.setAccessible(true);
        IBundleCoverage scenario = (IBundleCoverage) analyze.invoke(
                reporter, "scenario", new ExecutionDataStore(), true, false
        );
        IBundleCoverage complete = (IBundleCoverage) analyze.invoke(
                reporter, "complete", new ExecutionDataStore(), false, false
        );

        assertThat(scenario.getClassCounter().getTotalCount()).isZero();
        assertThat(complete.getClassCounter().getTotalCount()).isEqualTo(1);
    }

    @Test
    public void sourceLocatorResolvesSourcesFromConfiguredRootsInConfiguredOrder() throws Exception {
        JacocoReporter reporter = new JacocoReporter();
        Path firstSources = Files.createTempDirectory("jacoco-sources-first");
        Path secondSources = Files.createTempDirectory("jacoco-sources-second");
        temporaries.addAll(List.of(firstSources, secondSources));
        Path firstExample = firstSources.resolve("es/iti/wakamiti/jacoco/Example.java");
        Path secondExample = secondSources.resolve("es/iti/wakamiti/jacoco/Example.java");
        Path secondOnly = secondSources.resolve("es/iti/wakamiti/jacoco/SecondOnly.java");
        Files.createDirectories(firstExample.getParent());
        Files.createDirectories(secondExample.getParent());
        Files.writeString(firstExample, "first source");
        Files.writeString(secondExample, "second source");
        Files.writeString(secondOnly, "second-only source");
        reporter.setSources(List.of(firstSources, secondSources));
        reporter.setTabwidth(4);

        java.lang.reflect.Method getSourceLocator = JacocoReporter.class.getDeclaredMethod("getSourceLocator");
        getSourceLocator.setAccessible(true);
        ISourceFileLocator locator = (ISourceFileLocator) getSourceLocator.invoke(reporter);

        try (Reader resolved = locator.getSourceFile("es/iti/wakamiti/jacoco", "Example.java")) {
            assertThat(resolved).isNotNull();
            char[] content = new char[32];
            assertThat(new String(content, 0, resolved.read(content))).isEqualTo("first source");
        }
        try (Reader resolved = locator.getSourceFile("es/iti/wakamiti/jacoco", "SecondOnly.java")) {
            assertThat(resolved).isNotNull();
            char[] content = new char[32];
            assertThat(new String(content, 0, resolved.read(content))).isEqualTo("second-only source");
        }
        assertThat(locator.getSourceFile("es/iti/wakamiti/jacoco", "Missing.java")).isNull();
    }

    @Test
    public void modulesGenerateOneHtmlAndXmlGroupPerModule() throws Exception {
        Path parent = Files.createTempDirectory("jacoco-modules");
        Path out = parent.resolve("out");
        Path xml = parent.resolve("xml");
        Path html = parent.resolve("html");
        Path apiClasses = Files.createTempDirectory("jacoco-api-classes");
        Path coreClasses = Files.createTempDirectory("jacoco-core-classes");
        copyClass(apiClasses, JacocoReporter.class);
        copyClass(coreClasses, JacocoConfig.class);
        temporaries.addAll(List.of(parent, out, xml, html, apiClasses, coreClasses, Path.of(out + ".exec"),
                Path.of(xml + ".xml")));

        JacocoReporter reporter = modularReporter(out, xml, html, JacocoMergeMode.ALL, new LinkedHashMap<>(Map.of(
                "api", new JacocoModule(List.of(apiClasses), List.of()),
                "core", new JacocoModule(List.of(coreClasses), List.of())
        )));

        reporter.eventReceived(testCaseEvent("TC"));
        reporter.eventReceived(new Event(Event.AFTER_WRITE_OUTPUT_FILES, Instant.now(), null));

        assertThat(html.resolve("index.html")).exists();
        assertThat(html.resolve("api/index.html")).exists();
        assertThat(html.resolve("core/index.html")).exists();
        assertThat(html.resolve("api/es.iti.wakamiti.jacoco/JacocoReporter.html")).exists();
        assertThat(html.resolve("api/es.iti.wakamiti.jacoco/JacocoConfig.html")).doesNotExist();
        assertThat(html.resolve("core/es.iti.wakamiti.jacoco/JacocoConfig.html")).exists();
        assertThat(html.resolve("core/es.iti.wakamiti.jacoco/JacocoReporter.html")).doesNotExist();
        assertThat(Files.readString(Path.of(xml + ".xml")))
                .contains("<group name=\"api\">", "<group name=\"core\">");
    }

    @Test
    public void modulesKeepTheConfiguredOrderInTheRootReport() throws Exception {
        Path parent = Files.createTempDirectory("jacoco-modules-order");
        Path out = parent.resolve("out");
        Path xml = parent.resolve("xml");
        Path apiClasses = Files.createTempDirectory("jacoco-api-classes");
        Path coreClasses = Files.createTempDirectory("jacoco-core-classes");
        copyClass(apiClasses, JacocoReporter.class);
        copyClass(coreClasses, JacocoConfig.class);
        temporaries.addAll(List.of(parent, out, xml, apiClasses, coreClasses, Path.of(out + ".exec"),
                Path.of(xml + ".xml")));

        Map<String, JacocoModule> modules = new LinkedHashMap<>();
        modules.put("zeta", new JacocoModule(List.of(apiClasses), List.of()));
        modules.put("alpha", new JacocoModule(List.of(coreClasses), List.of()));
        JacocoReporter reporter = modularReporter(out, xml, null, JacocoMergeMode.ALL, modules);

        reporter.eventReceived(testCaseEvent("TC"));
        reporter.eventReceived(new Event(Event.AFTER_WRITE_OUTPUT_FILES, Instant.now(), null));

        assertThat(Files.readString(Path.of(xml + ".xml")))
                .containsSubsequence("<group name=\"zeta\">", "<group name=\"alpha\">");
    }

    @Test
    public void modulesResolveSourcesOnlyFromTheirOwnSourceRoots() throws Exception {
        Path parent = Files.createTempDirectory("jacoco-modules-sources");
        Path out = parent.resolve("out");
        Path html = parent.resolve("html");
        Path apiClasses = Files.createTempDirectory("jacoco-api-classes");
        Path coreClasses = Files.createTempDirectory("jacoco-core-classes");
        Path apiSources = Files.createTempDirectory("jacoco-api-sources");
        Path coreSources = Files.createTempDirectory("jacoco-core-sources");
        copyClass(apiClasses, JacocoReporter.class);
        copyClass(coreClasses, JacocoConfig.class);
        // api sources hold the source of the class that belongs to the core module, and the other way round
        writeSource(apiSources, "es/iti/wakamiti/jacoco/JacocoReporter.java");
        writeSource(apiSources, "es/iti/wakamiti/jacoco/JacocoConfig.java");
        temporaries.addAll(List.of(parent, out, html, apiClasses, coreClasses, apiSources, coreSources,
                Path.of(out + ".exec")));

        JacocoReporter reporter = modularReporter(out, null, html, JacocoMergeMode.ALL, new LinkedHashMap<>(Map.of(
                "api", new JacocoModule(List.of(apiClasses), List.of(apiSources)),
                "core", new JacocoModule(List.of(coreClasses), List.of(coreSources))
        )));

        reporter.eventReceived(testCaseEvent("TC"));
        reporter.eventReceived(new Event(Event.AFTER_WRITE_OUTPUT_FILES, Instant.now(), null));

        assertThat(html.resolve("api/es.iti.wakamiti.jacoco/JacocoReporter.java.html")).exists();
        assertThat(html.resolve("core/es.iti.wakamiti.jacoco/JacocoConfig.java.html")).doesNotExist();
    }

    @Test
    public void modulesAreAlsoAppliedToEachHostReport() throws Exception {
        Path parent = Files.createTempDirectory("jacoco-modules-host");
        Path out = parent.resolve("out");
        Path html = parent.resolve("html");
        Path apiClasses = Files.createTempDirectory("jacoco-api-classes");
        copyClass(apiClasses, JacocoReporter.class);
        temporaries.addAll(List.of(parent, out, html, apiClasses, Path.of(out + "-first.exec"),
                Path.of(out + "-second.exec")));

        JacocoReporter reporter = modularReporter(out, null, html, JacocoMergeMode.HOST, new LinkedHashMap<>(Map.of(
                "api", new JacocoModule(List.of(apiClasses), List.of())
        )));
        reporter.setHosts(List.of("first:6300", "second:6301"));
        // host reports only include the classes present in the execution data of the host
        ExecutionData covered = new ExecutionData(
                classId(JacocoReporter.class), "es/iti/wakamiti/jacoco/JacocoReporter", allHits(4096)
        );
        ExecDumpClient dumpClient = mock(ExecDumpClient.class);
        when(dumpClient.dump(anyString(), anyInt())).thenAnswer(invocation -> executionDataLoader(covered));
        setPrivate(reporter, "dumpClient", dumpClient);

        reporter.eventReceived(testCaseEvent("TC"));
        reporter.eventReceived(new Event(Event.AFTER_WRITE_OUTPUT_FILES, Instant.now(), null));

        assertThat(Path.of(html + "-first/api/index.html")).exists();
        assertThat(Path.of(html + "-second/api/index.html")).exists();
    }

    @Test
    public void scenarioReportsOmitModulesWithoutCoveredClasses() throws Exception {
        Path parent = Files.createTempDirectory("jacoco-modules-empty");
        Path out = parent.resolve("out");
        Path xml = parent.resolve("xml");
        Path apiClasses = Files.createTempDirectory("jacoco-api-classes");
        Path coreClasses = Files.createTempDirectory("jacoco-core-classes");
        copyClass(apiClasses, JacocoReporter.class);
        copyClass(coreClasses, JacocoConfig.class);
        temporaries.addAll(List.of(parent, out, xml, apiClasses, coreClasses));

        // no execution data, so no class is covered in a per-scenario report
        JacocoReporter reporter = modularReporter(out, xml, null, JacocoMergeMode.NONE, new LinkedHashMap<>(Map.of(
                "api", new JacocoModule(List.of(apiClasses), List.of()),
                "core", new JacocoModule(List.of(coreClasses), List.of())
        )));

        reporter.eventReceived(testCaseEvent("TC"));

        assertThat(xml.resolve("TC.xml")).exists();
        assertThat(Files.readString(xml.resolve("TC.xml")))
                .doesNotContain("<group name=\"api\">", "<group name=\"core\">");
    }

    @Test
    public void classesWithoutModulesProduceASingleBundleWithoutGroups() throws Exception {
        Path parent = Files.createTempDirectory("jacoco-no-modules");
        Path out = parent.resolve("out");
        Path xml = parent.resolve("xml");
        Path classes = Files.createTempDirectory("jacoco-classes");
        copyClass(classes, JacocoReporter.class);
        temporaries.addAll(List.of(parent, out, xml, classes, Path.of(out + ".exec"), Path.of(xml + ".xml")));

        JacocoReporter reporter = modularReporter(out, xml, null, JacocoMergeMode.ALL, null);
        reporter.setClasses(List.of(classes));
        reporter.setSources(List.of());

        reporter.eventReceived(testCaseEvent("TC"));
        reporter.eventReceived(new Event(Event.AFTER_WRITE_OUTPUT_FILES, Instant.now(), null));

        assertThat(Files.readString(Path.of(xml + ".xml")))
                .contains("es/iti/wakamiti/jacoco/JacocoReporter")
                .doesNotContain("<group");
    }

    @Test
    public void moduleAnalysisFailureIsReportedAndDoesNotGenerateTheReport() throws Exception {
        Path parent = Files.createTempDirectory("jacoco-modules-failure");
        Path out = parent.resolve("out");
        Path xml = parent.resolve("xml");
        Path apiClasses = Files.createTempDirectory("jacoco-api-classes");
        Path brokenClasses = Files.createTempDirectory("jacoco-broken-classes");
        copyClass(apiClasses, JacocoReporter.class);
        // valid class magic number followed by garbage: JaCoCo ignores anything that does not look like a class
        Files.write(brokenClasses.resolve("Broken.class"), new byte[]{
                (byte) 0xCA, (byte) 0xFE, (byte) 0xBA, (byte) 0xBE, 0, 0, 0, 52, 0, 0, 0, 0
        });
        temporaries.addAll(List.of(parent, out, xml, apiClasses, brokenClasses, Path.of(out + ".exec"),
                Path.of(xml + ".xml")));

        Map<String, JacocoModule> modules = new LinkedHashMap<>();
        modules.put("api", new JacocoModule(List.of(apiClasses), List.of()));
        modules.put("broken", new JacocoModule(List.of(brokenClasses), List.of()));
        JacocoReporter reporter = modularReporter(out, xml, null, JacocoMergeMode.ALL, modules);
        reporter.eventReceived(testCaseEvent("TC"));
        Event finalEvent = new Event(Event.AFTER_WRITE_OUTPUT_FILES, Instant.now(), null);

        assertThatThrownBy(() -> reporter.eventReceived(finalEvent))
                .isInstanceOf(WakamitiException.class)
                .hasMessageContaining("Cannot generate jacoco coverage report");
    }

    private JacocoReporter modularReporter(
            Path out,
            Path xml,
            Path html,
            JacocoMergeMode mergeMode,
            Map<String, JacocoModule> modules
    ) throws Exception {
        JacocoReporter reporter = new JacocoReporter();
        reporter.setHosts(List.of("localhost:6300"));
        reporter.setMergeMode(mergeMode);
        reporter.setOutput(out);
        reporter.setXml(xml);
        reporter.setHtml(html);
        reporter.setTabwidth(4);
        reporter.setName("Report");
        if (modules != null) {
            reporter.setModules(modules);
        }
        ExecDumpClient dumpClient = mock(ExecDumpClient.class);
        when(dumpClient.dump(anyString(), anyInt())).thenAnswer(invocation -> new ExecFileLoader());
        setPrivate(reporter, "dumpClient", dumpClient);
        return reporter;
    }

    private static boolean[] allHits(
            int size
    ) {
        boolean[] probes = new boolean[size];
        java.util.Arrays.fill(probes, true);
        return probes;
    }

    private long classId(
            Class<?> type
    ) throws IOException {
        long[] id = new long[1];
        try (InputStream input = type.getResourceAsStream(type.getSimpleName() + ".class")) {
            new Analyzer(new ExecutionDataStore(), coverage -> id[0] = coverage.getId())
                    .analyzeClass(input, type.getName());
        }
        return id[0];
    }

    private void writeSource(
            Path root,
            String relativePath
    ) throws IOException {
        Path file = root.resolve(relativePath);
        Files.createDirectories(file.getParent());
        Files.writeString(file, "class Example {\n}\n");
    }

    private static void setPrivate(
            Object target,
            String field,
            Object value
    ) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }

    private Event hookEvent(
            String id,
            Result result
    ) {
        PlanNodeSnapshot snapshot = mock(PlanNodeSnapshot.class);
        when(snapshot.getNodeType()).thenReturn(NodeType.LIFECYCLE_HOOK);
        when(snapshot.getId()).thenReturn(id);
        when(snapshot.getResult()).thenReturn(result);
        return new Event(Event.NODE_RUN_FINISHED, Instant.now(), snapshot);
    }

    private Event testCaseEvent(
            String id
    ) {
        PlanNodeSnapshot snapshot = mock(PlanNodeSnapshot.class);
        when(snapshot.getNodeType()).thenReturn(NodeType.TEST_CASE);
        when(snapshot.getId()).thenReturn(id);
        return new Event(Event.NODE_RUN_FINISHED, Instant.now(), snapshot);
    }

    private static Object getPrivate(
            Object target,
            String field
    ) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        return f.get(target);
    }

    private ExecFileLoader executionDataLoader(
            ExecutionData... data
    ) {
        ExecFileLoader loader = new ExecFileLoader();
        for (ExecutionData executionData : data) {
            loader.getExecutionDataStore().put(executionData);
        }
        return loader;
    }

    private List<String> executionDataNames(
            File file
    ) throws IOException {
        ExecFileLoader loader = new ExecFileLoader();
        loader.load(file);
        return loader.getExecutionDataStore().getContents().stream()
                .map(ExecutionData::getName)
                .toList();
    }

    private void copyClass(
            Path root,
            Class<?> type
    ) throws IOException {
        Path file = root.resolve(type.getName().replace('.', '/') + ".class");
        Files.createDirectories(file.getParent());
        try (InputStream input = type.getResourceAsStream(type.getSimpleName() + ".class")) {
            Files.copy(input, file);
        }
    }

}
