/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.report.html.test;


import static org.xmlunit.assertj.XmlAssert.assertThat;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.xml.parsers.ParserConfigurationException;

import org.custommonkey.xmlunit.HTMLDocumentBuilder;
import org.custommonkey.xmlunit.TolerantSaxDocumentBuilder;
import org.custommonkey.xmlunit.XMLUnit;
import org.junit.BeforeClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.xml.sax.SAXException;

import es.iti.wakamiti.api.WakamitiAPI;
import es.iti.wakamiti.api.plan.PlanNodeSnapshot;
import es.iti.wakamiti.api.plan.Result;
import es.iti.wakamiti.report.html.FilteredSnapshot;
import es.iti.wakamiti.report.html.HtmlReportGenerator;
import es.iti.wakamiti.report.html.HtmlReportGeneratorConfig;


public class TestHtmlReportGenerator {

    private static Document xml;
    private static Document xml2;
    private static Document xml3;
    private static Document xmlNoExecution;
    private static Document xmlLifecycle;
    private static String html2;
    private static String htmlLifecycle;
    private static String templateSource;
    private static String scriptSource;

    @BeforeClass
    public static void setup() throws IOException, ParserConfigurationException, SAXException {
        xml = load("wakamiti",
                "htmlReport.output", "target/wakamiti.html",
                "htmlReport.title", "Test Report Title",
                "htmlReport.extra_info.value1", "Extra info 1",
                "htmlReport.extra_info.value2", "Extra info 2");
        xml2 = load("wakamiti_2", "htmlReport.output", "target/wakamiti_2.html");
        xml3 = load("wakamiti_huge", "htmlReport.output", "target/wakamiti_huge.html");
        xmlNoExecution = load("wakamiti_noExecution", "htmlReport.output", "target/wakamiti_noExecution.html");
        xmlLifecycle = load("wakamiti_lifecycle", "htmlReport.output", "target/wakamiti_lifecycle.html");
        html2 = Files.readString(Path.of("target/wakamiti_2.html"));
        htmlLifecycle = Files.readString(Path.of("target/wakamiti_lifecycle.html"));
        templateSource = Files.readString(Path.of("src/main/resources/report.ftl"));
        scriptSource = Files.readString(Path.of("src/main/resources/lib/global.js"));
    }

    private static Document load(
            String name,
            String... properties
    ) throws IOException, ParserConfigurationException, SAXException {
        try (Reader reader = Files
                .newBufferedReader(Paths.get("src/test/resources/" + name + ".json"), StandardCharsets.UTF_8)
        ) {
            PlanNodeSnapshot plan = WakamitiAPI.instance().planSerializer().read(reader);
            HtmlReportGenerator generator = new HtmlReportGenerator();
            generator.setConfiguration(new HtmlReportGeneratorConfig()
                    .defaultConfiguration()
                    .appendFromPairs(properties)
            );
            generator.report(plan);

            TolerantSaxDocumentBuilder tolerantSaxDocumentBuilder =
                    new TolerantSaxDocumentBuilder(XMLUnit.newTestParser());
            HTMLDocumentBuilder htmlDocumentBuilder = new HTMLDocumentBuilder(tolerantSaxDocumentBuilder);
            return htmlDocumentBuilder.parse(Files.readString(Path.of("target/" + name + ".html")));
        }
    }

    @Test
    public void testAggregateErrorPanels() throws IOException, ParserConfigurationException, SAXException {
        load("wakamiti_aggregate_errors",
                "htmlReport.output", "target/wakamiti_aggregate_errors.html",
                "htmlReport.extra_info.environment", "Integration test");

        try (Reader reader = Files.newBufferedReader(Path.of("src/test/resources/wakamiti_aggregate_errors.json"))) {
            PlanNodeSnapshot plan = WakamitiAPI.instance().planSerializer().read(reader);
            var features = FilteredSnapshot.of(plan.getChildren());
            org.assertj.core.api.Assertions.assertThat(features.get(0).getAggregateError())
                    .containsEntry("message", "Feature teardown <failed>")
                    .containsEntry("trace", "FeatureException: Feature teardown <failed>\n"
                            + "\tat Feature.tearDown(Feature.java:20)");
            org.assertj.core.api.Assertions.assertThat(features.get(1).getAggregateError()).isNull();
            org.assertj.core.api.Assertions.assertThat(features.get(0).getC().get(0).getAggregateError())
                    .containsEntry("message", "Scenario setup <failed>")
                    .containsEntry("trace", "SetupException: Scenario setup <failed>\n"
                            + "\tat Scenario.setUp(Scenario.java:30)");
            org.assertj.core.api.Assertions.assertThat(features.get(0).getC().get(1).getAggregateError()).isNull();
            var stepFailure = features.get(1).getC().get(0);
            org.assertj.core.api.Assertions.assertThat(stepFailure.getAggregateError()).isNull();
            org.assertj.core.api.Assertions.assertThat(stepFailure.getC().get(0).getM()).isEqualTo("Step failed");
            org.assertj.core.api.Assertions.assertThat(features.get(1).getC().get(1).getAggregateError())
                    .containsEntry("message", "Scenario teardown <failed>")
                    .containsEntry("trace", "TeardownException: Scenario teardown <failed>\n"
                            + "\tat Scenario.tearDown(Scenario.java:40)");
        }
    }

    @Test
    public void testReportTitle() {
        String elem = "//div[@id='report']/div[@class='navbar']/div[@class='report-info']/h1";

        assertThat(xml)
                .valueByXPath(elem + "/@title").isEqualTo("Test Report Title");
        assertThat(xml)
                .valueByXPath(elem + "/text()").isEqualTo("Test Report Title");

        assertThat(xml2)
                .valueByXPath(elem + "/@title").isEqualTo("Test Plan B");
        assertThat(xml2)
                .valueByXPath(elem + "/text()").isEqualTo("Test Plan B");
    }

    @Test
    public void testReportMetadata() {
        String elem = "//li[@class='details--item'][//*[@class='test--title']/text()='Run info']";

        assertThat(xml)
                .valueByXPath(elem + "//li[2]")
                .isEqualTo("Execution start Sep 27, 2019, 10:00:00 AM");
        assertThat(xml)
                .valueByXPath(elem + "//li[3]")
                .isEqualTo("Execution end Sep 27, 2019, 10:00:00 AM");
        assertThat(xml)
                .valueByXPath(elem + "//li[4]")
                .isEqualTo("Total duration 2h 24m 8s 410ms");
    }
//
//    @Test
//    public void testReportMenuToggles() {
//        String elem = "//*[contains(@class,\"nav-menu--control\")]";
//
//        assertThat(xml).valueByXPath("count(" + elem + ")").isEqualTo("6");
//
//        boolean[] tests = new boolean[]{false, true, true, true, false, false};
//
//        for (int i = 0; i < 6; i++) {
//            assertThat(xml)
//                    .valueByXPath("boolean(" + elem + "[" + (i + 1) + "][contains(@class,'toggle-switch--disabled')])")
//                    .isEqualTo(tests[i]);
//            assertThat(xml)
//                    .valueByXPath("boolean(" + elem + "[" + (i + 1) + "]/input/@checked)")
//                    .isEqualTo(!tests[i]);
//            assertThat(xml)
//                    .valueByXPath("boolean(" + elem + "[" + (i + 1) + "]/input/@disabled)")
//                    .isEqualTo(tests[i]);
//        }
//
//    }
//
//    @Test
//    public void testReportMenuIndex() {
//        String elem = "//*[@class='nav-menu--section']//a/@href";
//        assertThat(xml).nodesByXPath(elem)
//                .extractingText()
//                .containsExactly("#a327ycn3219c", "#CP-A", "#CP-B",
//                        "#jt9043uv30", "#CP-C", "#CP-D1", "#CP-D2");
//    }

    @Test
    public void testReportExtraInfo() {
        assertThat(xml)
                .nodesByXPath("//*[text()='Extra info 1']")
                .exist();
        assertThat(xml)
                .nodesByXPath("//*[text()='Extra info 2']")
                .exist();

        assertThat(xml2)
                .nodesByXPath("//*[text()='Extra info 1']")
                .doNotExist();
        assertThat(xml2)
                .nodesByXPath("//*[text()='Extra info 2']")
                .doNotExist();
    }

    @Test
    public void testFilteredSnapshotIncludesReturnedValue() throws IOException {
        try (Reader reader = Files
                .newBufferedReader(Paths.get("src/test/resources/wakamiti_2.json"), StandardCharsets.UTF_8)
        ) {
            PlanNodeSnapshot plan = WakamitiAPI.instance().planSerializer().read(reader);
            FilteredSnapshot snapshot = FilteredSnapshot.of(plan.getChildren().get(0).getChildren().get(0)
                    .getChildren().get(2).getChildren().get(0));

            assertThat(snapshot.getResponse()).isEqualTo("{\"alpha\":1,\"nested\":{\"beta\":2}}");
        }
    }

    @Test
    public void testReportTemplateIncludesPrettyToggleForStructuredResponses() {
        org.assertj.core.api.Assertions.assertThat(templateSource)
                .contains("<%#response%>")
                .contains("<%#prettyResponse%>")
                .contains("step--body-heading\">Response</div>")
                .contains("class=\"step--format-button\"")
                .contains("data-action=\"toggle-response-format\"")
                .contains(">{ }</button>")
                .contains("class=\"step--response\"");
        org.assertj.core.api.Assertions.assertThat(html2)
                .contains("class=\"step--response\"");
    }

    @Test
    public void testReportTemplateIncludesChipSearchFilters() {
        assertThat(xml)
                .nodesByXPath("//div[@id='search-filters']//input[@id='search-input']")
                .hasSize(1);
        org.assertj.core.api.Assertions.assertThat(templateSource)
                .contains("id=\"search-chips\"")
                .contains("Press Enter or comma to add a filter");
        org.assertj.core.api.Assertions.assertThat(scriptSource)
                .contains("normalizeSearchToken")
                .contains("matchesSearchTokens")
                .contains("event.key !== 'Delete'");
    }

    @Test
    public void testLifecycleHooksPreserveFunctionalResultsInReport() {
        org.assertj.core.api.Assertions.assertThat(htmlLifecycle)
                .contains("Test 7 - Lifecycle hooks 1")
                .contains("Test 7 - Lifecycle hooks 2")
                .contains("Test 7 - Lifecycle hooks 3");

        assertThat(xmlLifecycle)
                .nodesByXPath("//input[@id='failed-toggle' and @checked and not(@disabled)]")
                .hasSize(1);
        assertThat(xmlLifecycle)
                .nodesByXPath("//input[@id='skipped-toggle' and @checked and not(@disabled)]")
                .hasSize(1);
        assertThat(xmlLifecycle)
                .nodesByXPath("//input[@id='passed-toggle' and @checked and not(@disabled)]")
                .hasSize(1);
    }

    @Test
    public void testLifecycleFixtureSeparatesHooksFromFunctionalResults() throws IOException {
        try (Reader reader = Files.newBufferedReader(
                Paths.get("src/test/resources/wakamiti_lifecycle.json"), StandardCharsets.UTF_8)) {
            PlanNodeSnapshot plan = WakamitiAPI.instance().planSerializer().read(reader);
            PlanNodeSnapshot feature = plan.getChildren().get(0);

            org.assertj.core.api.Assertions.assertThat(plan.getResult()).isEqualTo(Result.ERROR);
            org.assertj.core.api.Assertions.assertThat(plan.getTestCaseResults())
                    .containsEntry(Result.FAILED, 1L)
                    .containsEntry(Result.SKIPPED, 1L)
                    .containsEntry(Result.PASSED, 1L);
            org.assertj.core.api.Assertions.assertThat(plan.getChildrenResults())
                    .containsEntry(Result.ERROR, 2L)
                    .containsEntry(Result.FAILED, 1L);
            org.assertj.core.api.Assertions.assertThat(plan.getChildren())
                    .extracting(PlanNodeSnapshot::getSource)
                    .containsExactly(
                            "lifecycleHooks/failedStep.feature[3,1]",
                            "lifecycleHooks/beforeFails.feature[3,1]",
                            "lifecycleHooks/afterFails.feature[3,1]"
                    );
            assertUniqueSnapshotIds(plan, new java.util.HashSet<>());
            assertUniqueFilteredSnapshotIds(FilteredSnapshot.of(plan), new java.util.HashSet<>());

            java.util.List<FilteredSnapshot> children = FilteredSnapshot.of(feature.getChildren());

            org.assertj.core.api.Assertions.assertThat(children).hasSize(3);
            org.assertj.core.api.Assertions.assertThat(children.get(0).getLt()).isEqualTo("before");
            org.assertj.core.api.Assertions.assertThat(children.get(0).getK()).isEqualTo("Before fixture");
            org.assertj.core.api.Assertions.assertThat(children.get(2).getLt()).isEqualTo("after");
            org.assertj.core.api.Assertions.assertThat(children.get(1).getR()).isEqualTo(Result.FAILED);
            org.assertj.core.api.Assertions.assertThat(plan.getChildren().get(1).getChildren().get(1).getResult())
                    .isEqualTo(Result.SKIPPED);
            org.assertj.core.api.Assertions.assertThat(plan.getChildren().get(2).getChildren().get(1).getResult())
                    .isEqualTo(Result.PASSED);
        }
    }

    private void assertUniqueSnapshotIds(
            PlanNodeSnapshot node,
            java.util.Set<String> ids
    ) {
        if (node.getId() != null) {
            org.assertj.core.api.Assertions.assertThat(ids.add(node.getId()))
                    .as("Snapshot node ID must be unique: %s", node.getId())
                    .isTrue();
        }
        if (node.getChildren() != null) {
            node.getChildren().forEach(child -> assertUniqueSnapshotIds(child, ids));
        }
    }

    private void assertUniqueFilteredSnapshotIds(
            FilteredSnapshot node,
            java.util.Set<String> ids
    ) {
        if (node.getI() != null) {
            org.assertj.core.api.Assertions.assertThat(ids.add(node.getI()))
                    .as("Report node ID must be unique: %s", node.getI())
                    .isTrue();
        }
        if (node.getC() != null) {
            node.getC().forEach(child -> assertUniqueFilteredSnapshotIds(child, ids));
        }
    }

}
