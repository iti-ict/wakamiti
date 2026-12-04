/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.launcher.test;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.PrintStream;
import java.net.URISyntaxException;
import java.nio.charset.Charset;
import java.util.ArrayList;

import org.apache.commons.cli.ParseException;
import org.assertj.core.util.Files;
import org.junit.Test;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import org.slf4j.Logger;
import org.slf4j.MDC;

import es.iti.wakamiti.api.imconfig.Configuration;
import es.iti.wakamiti.api.util.WakamitiLogger;
import es.iti.wakamiti.launcher.CliArguments;
import es.iti.wakamiti.launcher.WakamitiLauncher;
import es.iti.wakamiti.launcher.WakamitiLauncherFetcher;
import es.iti.wakamiti.launcher.WakamitiRunner;


public class TestWakamitiLauncher {

    @Test
    public void testArguments() throws Exception {
        String args =
                "-modules es.iti.wakamiti:wakamiti.core:0.1.0,rest "
                        + "-f /var/lib/wakamiti.conf "
                        + "-Krest.host=localhost "
                        + "-MremoteRepositories=http://maven.com ";
        CliArguments result = new CliArguments().parse(args.split(" "));
        assertThat(result.modules()).containsExactly("es.iti.wakamiti:wakamiti.core:0.1.0", "rest");
        assertThat(result.wakamitiConfiguration().asMap()).contains(entry("rest.host", "localhost"));
        assertThat(result.mavenFetcherConfiguration().asMap())
                .contains(entry("remoteRepositories", "http://maven.com"));
        assertThat(new CliArguments().parse("--dry-run").isNoExecution()).isTrue();
        assertThat(new CliArguments().parse("-KdryRun=false", "--dry-run")
                .wakamitiConfiguration().get("dryRun", Boolean.class)).contains(true);
    }

    @Test
    public void testConfigurationFile() throws ParseException, URISyntaxException {
        Configuration configuration = new CliArguments().parse("-f", "src/test/resources/wakamiti.yaml")
                .wakamitiConfiguration();
        assertThat(configuration.get("something", String.class)).isPresent();
        assertThat(configuration.get("something", String.class))
                .contains("this_is_a_large_value_with_special_characters");
        assertThat(configuration.get("debug", Boolean.class)).contains(true);
        assertThat(configuration.get("dryRun", Boolean.class)).contains(true);
    }

    @Test
    public void testLogger() {
        File logDirectory = new File("target/testLogger-" + System.nanoTime());
        assertThat(logDirectory.mkdirs()).isTrue();
        String args = "--dry-run -KresourceTypes=gherkin -Klog.path=" + logDirectory.getPath() + " -Klog.level=debug";
        try (MockedConstruction<WakamitiLauncherFetcher> mockPaymentService =
                     Mockito.mockConstruction(WakamitiLauncherFetcher.class, (mock, context) ->
                             when(mock.fetchAndUpdateClasspath()).thenReturn(new ArrayList<>()))
        ) {
            try (MockedConstruction<WakamitiRunner> mockRunner =
                         Mockito.mockConstruction(WakamitiRunner.class, (mock, context) ->
                                 when(mock.run()).thenReturn(true))) {
                WakamitiLauncher.main(args.split(" "));
            }
        }

        Logger logger = WakamitiLogger.forClass(this.getClass());
        String consoleOutput = logMessages(logger, "Debug file message", "Info console and file message");
        assertThat(logDirectory.listFiles())
                .anyMatch(file -> file.getName().matches("wakamiti-\\d+\\.log")
                        && Files.linesOf(file, Charset.defaultCharset()).stream()
                                .anyMatch(l -> l.contains("Debug file message"))
                        && Files.linesOf(file, Charset.defaultCharset()).stream()
                                .anyMatch(l -> l.contains("Info console and file message")));
        assertThat(consoleOutput)
                .doesNotContain("Debug file message", "Info console and file message");
    }

    @Test
    public void testPerScenarioLogger() {
        File logDirectory = new File("target/testPerScenarioLogger-" + System.nanoTime());
        assertThat(logDirectory.mkdirs()).isTrue();
        String args = "--dry-run -KresourceTypes=gherkin -Klog.path=" + logDirectory.getPath()
                + " -Klog.perScenario=true -Klog.level=debug";
        try (MockedConstruction<WakamitiLauncherFetcher> mockPaymentService =
                     Mockito.mockConstruction(WakamitiLauncherFetcher.class, (mock, context) ->
                             when(mock.fetchAndUpdateClasspath()).thenReturn(new ArrayList<>()))
        ) {
            try (MockedConstruction<WakamitiRunner> mockRunner =
                         Mockito.mockConstruction(WakamitiRunner.class, (mock, context) ->
                                 when(mock.run()).thenReturn(true))) {
                WakamitiLauncher.main(args.split(" "));
            }
        }

        Logger logger = WakamitiLogger.forClass(this.getClass());
        MDC.put("wakamiti.scenarioId", "ID-01");
        logger.debug("Scenario debug log");
        logger.info("Scenario log");
        MDC.clear();
        logger.info("Execution log");

        assertThat(logDirectory.listFiles())
                .anyMatch(file -> file.getName().matches("wakamiti-\\d+-ID-01\\.log")
                        && Files.linesOf(file, Charset.defaultCharset()).stream()
                                .anyMatch(l -> l.contains("Scenario debug log"))
                        && Files.linesOf(file, Charset.defaultCharset()).stream().anyMatch(l -> l.contains("Scenario log")));
        assertThat(logDirectory.listFiles())
                .noneMatch(file -> Files.linesOf(file, Charset.defaultCharset()).stream().anyMatch(l -> l.contains("Execution log")));
    }

    @Test
    public void testConsoleShowsNoLogsWithoutDebug() {
        String consoleOutput = launchAndLog("--dry-run -KresourceTypes=gherkin -Klog.level=debug");

        assertThat(consoleOutput)
                .doesNotContain("Debug console message", "Info console message");
    }

    @Test
    public void testWarningsAndErrorsShowOnConsoleWithoutTraceAndWithTraceInLogFileWithoutDebug() {
        File logDirectory = new File("target/testWarningsAndErrors-" + System.nanoTime());
        assertThat(logDirectory.mkdirs()).isTrue();
        String args = "--dry-run -KresourceTypes=gherkin -Klog.path=" + logDirectory.getPath();
        try (MockedConstruction<WakamitiLauncherFetcher> fetcher =
                     Mockito.mockConstruction(WakamitiLauncherFetcher.class, (mock, context) ->
                             when(mock.fetchAndUpdateClasspath()).thenReturn(new ArrayList<>()))
        ) {
            try (MockedConstruction<WakamitiRunner> runner =
                         Mockito.mockConstruction(WakamitiRunner.class, (mock, context) ->
                                 when(mock.run()).thenReturn(true))) {
                WakamitiLauncher.main(args.split(" "));
            }
        }

        Logger logger = WakamitiLogger.forClass(this.getClass());
        PrintStream originalConsole = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream capturedConsole = new PrintStream(output, true, Charset.defaultCharset())) {
            System.setOut(capturedConsole);
            logger.info("Info message");
            logger.warn("Warning message");
            logger.error("Error message", new IllegalStateException("Cause message"));
        } finally {
            System.setOut(originalConsole);
        }

        assertThat(output.toString(Charset.defaultCharset()).replaceAll("\\u001B\\[[0-9;]*m", "").lines().toList())
                .containsExactly("Warning message", "Error message");
        assertThat(logDirectory.listFiles()).anyMatch(file ->
                Files.linesOf(file, Charset.defaultCharset()).stream().anyMatch(l -> l.contains("Warning message"))
                        && Files.linesOf(file, Charset.defaultCharset()).stream()
                        .anyMatch(l -> l.contains("IllegalStateException")));
    }

    @Test
    public void testConsoleShowsLogsWithDebugOption() {
        String consoleOutput = launchAndLog("--debug --dry-run -KresourceTypes=gherkin -Klog.level=debug");

        assertThat(consoleOutput)
                .contains("Debug console message", "Info console message");
    }

    @Test
    public void testDebugUsesInfoLevelByDefault() {
        String consoleOutput = launchAndLog("--debug --dry-run -KresourceTypes=gherkin");

        assertThat(consoleOutput)
                .contains("Info console message")
                .doesNotContain("Debug console message");
    }

    @Test
    public void testConsoleShowsLogsWithDebugConfiguration() {
        String consoleOutput = launchAndLog("--dry-run -KresourceTypes=gherkin -Kdebug=true -Klog.level=debug");

        assertThat(consoleOutput)
                .contains("Debug console message", "Info console message");
    }

    private String launchAndLog(
            String args
    ) {
        try (MockedConstruction<WakamitiLauncherFetcher> mockPaymentService =
                     Mockito.mockConstruction(WakamitiLauncherFetcher.class, (mock, context) ->
                             when(mock.fetchAndUpdateClasspath()).thenReturn(new ArrayList<>()))
        ) {
            try (MockedConstruction<WakamitiRunner> mockRunner =
                         Mockito.mockConstruction(WakamitiRunner.class, (mock, context) ->
                                 when(mock.run()).thenReturn(true))) {
                WakamitiLauncher.main(args.split(" "));
            }
        }
        Logger logger = WakamitiLogger.forClass(this.getClass());
        return logMessages(logger, "Debug console message", "Info console message");
    }

    @Test
    public void testRepeatedWakamitiArgumentIsAccumulated() throws Exception {
        CliArguments result = new CliArguments().parse(
                "-KresourcePath=path1",
                "-KresourcePath=path2"
        );
        assertThat(result.wakamitiConfiguration().getList("resourcePath", String.class))
                .containsExactly("path1", "path2");
    }

    @Test
    public void testRepeatedScalarWakamitiArgumentIsAccumulated() throws Exception {
        CliArguments result = new CliArguments().parse(
                "-Krest.host=host1",
                "-Krest.host=host2"
        );
        assertThat(result.wakamitiConfiguration().getList("rest.host", String.class))
                .containsExactly("host1", "host2");
    }

    @Test
    public void testSingleWakamitiArgumentKeepsCommaAsValue() throws Exception {
        CliArguments result = new CliArguments().parse("-KresourcePath=path1,path2");
        assertThat(result.wakamitiConfiguration().getList("resourcePath", String.class))
                .containsExactly("path1,path2");
    }

    @Test
    public void testRepeatedModulesAreAccumulated() throws Exception {
        CliArguments result = new CliArguments().parse(
                "-m", "module-a",
                "-m", "module-b",
                "-m", "module-c,module-d"
        );
        assertThat(result.modules()).containsExactly("module-a", "module-b", "module-c", "module-d");
    }

    private String logMessages(
            Logger logger,
            String debugMessage,
            String infoMessage
    ) {
        PrintStream originalConsole = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream capturedConsole = new PrintStream(output, true, Charset.defaultCharset())) {
            System.setOut(capturedConsole);
            logger.debug(debugMessage);
            logger.info(infoMessage);
        } finally {
            System.setOut(originalConsole);
        }
        return output.toString(Charset.defaultCharset());
    }

}
