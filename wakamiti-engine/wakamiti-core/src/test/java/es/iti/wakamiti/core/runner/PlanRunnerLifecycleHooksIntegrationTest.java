/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.core.runner;


import static es.iti.wakamiti.api.WakamitiConfiguration.NON_REGISTERED_STEP_PROVIDERS;
import static es.iti.wakamiti.api.WakamitiConfiguration.RESOURCE_PATH;
import static es.iti.wakamiti.api.WakamitiConfiguration.RESOURCE_TYPES;
import static es.iti.wakamiti.api.WakamitiConfiguration.STOP_EXECUTION_ON_ERROR;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import es.iti.wakamiti.api.WakamitiConfiguration;
import es.iti.wakamiti.api.imconfig.Configuration;
import es.iti.wakamiti.api.plan.NodeType;
import es.iti.wakamiti.api.plan.PlanNode;
import es.iti.wakamiti.api.plan.PlanNodeSnapshot;
import es.iti.wakamiti.api.plan.Result;
import es.iti.wakamiti.core.JsonPlanSerializer;
import es.iti.wakamiti.core.Wakamiti;
import es.iti.wakamiti.core.gherkin.GherkinResourceType;


public class PlanRunnerLifecycleHooksIntegrationTest {

    private static final String FEATURES_ROOT = "src/test/resources/features/lifecycleProbe/";
    private static final Path REPORTS_DIR = Path.of("target", "lifecycle-error-reports");

    @Before
    @After
    public void resetProbe() {
        LifecycleProbeSteps.reset();
    }

    @Test
    public void executesPlanAndFeatureHooksAroundImplementedFeatures() {
        run("implemented", Configuration.factory().empty());

        assertThat(LifecycleProbeSteps.events()).containsExactly(
                "PLAN_SET_UP",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "PLAN_TEAR_DOWN"
        );
    }

    @Test
    public void preservesLifecycleBackendStateAndScenarioContext() {
        run("implemented", Configuration.factory().empty());

        assertThat(LifecycleProbeSteps.planSetUpInstance())
                .isEqualTo(LifecycleProbeSteps.planTearDownInstance());
        assertThat(LifecycleProbeSteps.featureSetUpInstances())
                .containsExactlyElementsOf(LifecycleProbeSteps.featureTearDownInstances());
        assertThat(LifecycleProbeSteps.scenarioContexts()).containsOnly(true);
        assertThat(es.iti.wakamiti.api.WakamitiStepRunContext.current()).isNull();
    }

    @Test
    public void skipsPlanAndFeatureHooksWhenDefinitionsHaveNoImplementation() {
        PlanNode plan = run("definitionOnly", Configuration.factory().empty());

        assertThat(LifecycleProbeSteps.events()).isEmpty();
        assertThat(plan.result()).contains(Result.NOT_IMPLEMENTED);
        assertThat(feature(plan, "Definition only").result()).contains(Result.NOT_IMPLEMENTED);
    }

    @Test
    public void runsPlanHooksButSkipsFeatureHooksForDefinitionOnlyFeatureInMixedPlan() {
        PlanNode plan = run("mixed", Configuration.factory().empty());

        assertThat(LifecycleProbeSteps.events()).containsExactly(
                "PLAN_SET_UP",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "PLAN_TEAR_DOWN"
        );
        assertThat(feature(plan, "Definition only").result()).contains(Result.NOT_IMPLEMENTED);
        assertThat(feature(plan, "Implemented feature").result()).contains(Result.PASSED);
    }

    @Test
    public void doesNotRunLifecycleOperationsInDryRun() {
        Configuration configuration = Configuration.factory().fromPairs(WakamitiConfiguration.DRY_RUN, "true");

        run("implemented", configuration);

        assertThat(LifecycleProbeSteps.events()).isEmpty();
    }

    @Test
    public void continuesAfterPlanSetUpErrorAndRunsPlanTearDownWhenStopOnErrorIsDisabled() throws IOException {
        LifecycleProbeSteps.failAt(LifecycleProbeSteps.FailurePoint.PLAN_SET_UP);

        Path report = REPORTS_DIR.resolve("plan-setup.json");
        PlanNode plan = runWithReport(report, Configuration.factory().empty());

        assertThat(LifecycleProbeSteps.events()).containsExactly(
                "PLAN_SET_UP",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "PLAN_TEAR_DOWN"
        );
        assertThat(plan.result()).contains(Result.ERROR);
        assertThat(feature(plan, "First feature").result()).contains(Result.PASSED);
        assertThat(feature(plan, "Second feature").result()).contains(Result.PASSED);
        assertLifecycleErrorRecorded(readReport(report), "forced PLAN_SET_UP error", "setUpPlan");
    }

    @Test
    public void stopsAfterPlanSetUpErrorAndRunsPlanTearDownWhenStopOnErrorIsEnabled() {
        LifecycleProbeSteps.failAt(LifecycleProbeSteps.FailurePoint.PLAN_SET_UP);

        PlanNode plan = run("implemented", stopOnError());

        assertThat(LifecycleProbeSteps.events()).containsExactly("PLAN_SET_UP", "PLAN_TEAR_DOWN");
        assertThat(plan.result()).contains(Result.ERROR);
        assertThat(feature(plan, "First feature").result()).contains(Result.SKIPPED);
        assertThat(feature(plan, "Second feature").result()).contains(Result.SKIPPED);
    }

    @Test
    public void marksPlanAsErrorWhenPlanTearDownFails() throws IOException {
        LifecycleProbeSteps.failAt(LifecycleProbeSteps.FailurePoint.PLAN_TEAR_DOWN);

        Path report = REPORTS_DIR.resolve("plan-teardown.json");
        PlanNode plan = runWithReport(report, Configuration.factory().empty());

        assertThat(LifecycleProbeSteps.events()).containsExactly(
                "PLAN_SET_UP",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "PLAN_TEAR_DOWN"
        );
        assertThat(plan.result()).contains(Result.ERROR);
        assertThat(feature(plan, "First feature").result()).contains(Result.PASSED);
        assertThat(feature(plan, "Second feature").result()).contains(Result.PASSED);
        assertLifecycleErrorRecorded(readReport(report), "forced PLAN_TEAR_DOWN error", "tearDownPlan");
    }

    @Test
    public void continuesAfterFeatureSetUpErrorWhenStopOnErrorIsDisabled() {
        LifecycleProbeSteps.failAt(LifecycleProbeSteps.FailurePoint.FEATURE_SET_UP);

        PlanNode plan = run("implemented", Configuration.factory().empty());

        assertThat(LifecycleProbeSteps.events()).containsExactly(
                "PLAN_SET_UP",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "PLAN_TEAR_DOWN"
        );
        assertThat(feature(plan, "First feature").result()).contains(Result.ERROR);
        assertThat(feature(plan, "Second feature").result()).contains(Result.ERROR);
    }

    @Test
    public void stopsAfterFeatureSetUpErrorAndStillRunsScopeTeardownsWhenEnabled() throws IOException {
        LifecycleProbeSteps.failAt(LifecycleProbeSteps.FailurePoint.FEATURE_SET_UP);

        Path report = REPORTS_DIR.resolve("feature-setup.json");
        PlanNode plan = runWithReport(report, stopOnError());

        assertThat(LifecycleProbeSteps.events()).containsExactly(
                "PLAN_SET_UP", "FEATURE_SET_UP", "FEATURE_TEAR_DOWN", "PLAN_TEAR_DOWN"
        );
        assertThat(feature(plan, "First feature").result()).contains(Result.ERROR);
        assertThat(feature(plan, "Second feature").result()).contains(Result.SKIPPED);
        assertFeatureErrorRecorded(readReport(report), "forced FEATURE_SET_UP error", "setUpFeature");
    }

    @Test
    public void stopsAfterFeatureTearDownErrorWhenEnabled() throws IOException {
        LifecycleProbeSteps.failAt(LifecycleProbeSteps.FailurePoint.FEATURE_TEAR_DOWN);

        Path report = REPORTS_DIR.resolve("feature-teardown.json");
        PlanNode plan = runWithReport(report, stopOnError());

        assertThat(LifecycleProbeSteps.events()).containsExactly(
                "PLAN_SET_UP",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "PLAN_TEAR_DOWN"
        );
        assertThat(feature(plan, "First feature").result()).contains(Result.ERROR);
        assertThat(feature(plan, "Second feature").result()).contains(Result.SKIPPED);
        assertFeatureErrorRecorded(readReport(report), "forced FEATURE_TEAR_DOWN error", "tearDownFeature");
    }

    @Test
    public void recordsScenarioSetupErrorInReportWithoutSkippingStepsWhenStopOnErrorIsDisabled() throws IOException {
        LifecycleProbeSteps.failAt(LifecycleProbeSteps.FailurePoint.SCENARIO_SET_UP);
        Path report = REPORTS_DIR.resolve("scenario-setup.json");

        runWithReport(report, Configuration.factory().empty());

        PlanNodeSnapshot scenario = firstScenario(readReport(report));
        assertLifecycleErrorRecorded(scenario, "forced SCENARIO_SET_UP error", "setUpScenario");
        assertThat(scenario.getChildren()).extracting(PlanNodeSnapshot::getResult).containsExactly(Result.PASSED);
    }

    @Test
    public void recordsScenarioTeardownErrorInReportAfterSuccessfulSteps() throws IOException {
        LifecycleProbeSteps.failAt(LifecycleProbeSteps.FailurePoint.SCENARIO_TEAR_DOWN);
        Path report = REPORTS_DIR.resolve("scenario-teardown.json");

        runWithReport(report, stopOnError());

        PlanNodeSnapshot scenario = firstScenario(readReport(report));
        assertLifecycleErrorRecorded(scenario, "forced SCENARIO_TEAR_DOWN error", "tearDownScenario");
        assertThat(scenario.getChildren()).extracting(PlanNodeSnapshot::getResult).containsExactly(Result.PASSED);
    }

    @Test
    public void keepsFirstScenarioHookErrorInReportWhenStepsAreSkipped() throws IOException {
        LifecycleProbeSteps.failAt(
                LifecycleProbeSteps.FailurePoint.SCENARIO_SET_UP,
                LifecycleProbeSteps.FailurePoint.SCENARIO_TEAR_DOWN
        );
        Path report = REPORTS_DIR.resolve("scenario-setup-and-teardown.json");

        runWithReport(report, stopOnError());

        PlanNodeSnapshot scenario = firstScenario(readReport(report));
        assertLifecycleErrorRecorded(scenario, "forced SCENARIO_SET_UP error", "setUpScenario");
        assertThat(scenario.getErrorTrace()).doesNotContain("forced SCENARIO_TEAR_DOWN error");
        assertThat(LifecycleProbeSteps.events()).containsSubsequence("SCENARIO_SET_UP", "SCENARIO_TEAR_DOWN");
        assertThat(scenario.getChildren()).extracting(PlanNodeSnapshot::getResult).containsExactly(Result.SKIPPED);
    }

    @Test
    public void keepsFirstHookErrorAtEachScopeWhenStopOnErrorIsDisabled() throws IOException {
        LifecycleProbeSteps.failAt(
                LifecycleProbeSteps.FailurePoint.PLAN_SET_UP,
                LifecycleProbeSteps.FailurePoint.PLAN_TEAR_DOWN,
                LifecycleProbeSteps.FailurePoint.FEATURE_SET_UP,
                LifecycleProbeSteps.FailurePoint.FEATURE_TEAR_DOWN,
                LifecycleProbeSteps.FailurePoint.SCENARIO_SET_UP,
                LifecycleProbeSteps.FailurePoint.SCENARIO_TEAR_DOWN
        );
        Path report = REPORTS_DIR.resolve("first-lifecycle-errors.json");

        runWithReport(report, Configuration.factory().fromPairs(STOP_EXECUTION_ON_ERROR, "false"));

        assertThat(LifecycleProbeSteps.events()).containsExactly(
                "PLAN_SET_UP",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "PLAN_TEAR_DOWN"
        );
        PlanNodeSnapshot plan = readReport(report);
        assertLifecycleErrorRecorded(plan, "forced PLAN_SET_UP error", "setUpPlan");
        assertThat(plan.getErrorTrace()).doesNotContain("forced PLAN_TEAR_DOWN error");
        assertThat(plan.getChildren()).allSatisfy(feature -> {
            assertLifecycleErrorRecorded(feature, "forced FEATURE_SET_UP error", "setUpFeature");
            assertThat(feature.getErrorTrace()).doesNotContain("forced FEATURE_TEAR_DOWN error");
            assertThat(feature.getChildren()).allSatisfy(scenario -> {
                assertLifecycleErrorRecorded(scenario, "forced SCENARIO_SET_UP error", "setUpScenario");
                assertThat(scenario.getErrorTrace()).doesNotContain("forced SCENARIO_TEAR_DOWN error");
            });
        });
    }

    @Test
    public void skipsRemainingScenariosAndRunsAfterHookWhenBeforeHookFailsAndStopOnErrorIsDisabled() {
        PlanNode plan = run("beforeFails", Configuration.factory().empty());

        assertThat(LifecycleProbeSteps.events()).containsExactly(
                "PLAN_SET_UP", "FEATURE_SET_UP",
                "SCENARIO_SET_UP", "FAILING_STEP", "SCENARIO_TEAR_DOWN",
                "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "PLAN_TEAR_DOWN"
        );
        PlanNode firstFeature = feature(plan, "Feature with failing before hook");
        PlanNode secondFeature = feature(plan, "Second feature");
        assertThat(firstFeature.result()).contains(Result.ERROR);
        assertStepResults(featureChild(firstFeature, "Failing setup"), Result.ERROR, Result.SKIPPED);
        assertSkippedTree(featureChild(firstFeature, "Functional scenario"));
        assertPassedTree(featureChild(firstFeature, "Cleanup"));
        assertPassedTree(secondFeature);
    }

    @Test
    public void runsAfterHookAndSkipsRemainingFeaturesWhenBeforeHookFailsAndStopOnErrorIsEnabled() {
        PlanNode plan = run("beforeFails", stopOnError());

        assertThat(LifecycleProbeSteps.events()).containsExactly(
                "PLAN_SET_UP", "FEATURE_SET_UP", "SCENARIO_SET_UP", "FAILING_STEP", "SCENARIO_TEAR_DOWN",
                "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN",
                "FEATURE_TEAR_DOWN", "PLAN_TEAR_DOWN"
        );
        PlanNode firstFeature = feature(plan, "Feature with failing before hook");
        assertThat(firstFeature.result()).contains(Result.ERROR);
        assertStepResults(featureChild(firstFeature, "Failing setup"), Result.ERROR, Result.SKIPPED);
        assertSkippedTree(featureChild(firstFeature, "Functional scenario"));
        assertPassedTree(featureChild(firstFeature, "Cleanup"));
        assertSkippedTree(feature(plan, "Second feature"));
    }

    @Test
    public void skipsRemainingAfterStepsWhenAnAfterStepFails() {
        PlanNode plan = run("afterFails", stopOnError());

        assertThat(LifecycleProbeSteps.events()).containsExactly(
                "PLAN_SET_UP",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN",
                "SCENARIO_SET_UP", "FAILING_ASSERTION_STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "FEATURE_SET_UP", "SCENARIO_SET_UP", "STEP", "SCENARIO_TEAR_DOWN", "FEATURE_TEAR_DOWN",
                "PLAN_TEAR_DOWN"
        );
        PlanNode failingFeature = feature(plan, "Feature with failing after hook");
        assertThat(failingFeature.result()).contains(Result.FAILED);
        assertStepResults(featureChild(failingFeature, "Failing cleanup"), Result.FAILED, Result.SKIPPED);
        assertPassedTree(feature(plan, "Second feature"));
    }

    @Test
    public void aggregatesFunctionalAndLifecycleResultsForMixedHookOutcomes() {
        PlanNode plan = run("reportResults", Configuration.factory().empty());

        PlanNode failedStepFeature = feature(plan, "Feature with failed functional scenario");
        assertPassedTree(featureChild(failedStepFeature, "Setup"));
        assertFailedTree(featureChild(failedStepFeature, "Functional scenario"));
        assertPassedTree(featureChild(failedStepFeature, "Cleanup"));
        assertThat(failedStepFeature.result()).contains(Result.FAILED);

        PlanNode beforeFailsFeature = feature(plan, "Feature with failing before hook");
        assertErrorTree(featureChild(beforeFailsFeature, "Failing setup"));
        assertSkippedTree(featureChild(beforeFailsFeature, "Functional scenario"));
        assertPassedTree(featureChild(beforeFailsFeature, "Cleanup"));
        assertThat(beforeFailsFeature.result()).contains(Result.ERROR);

        PlanNode afterFailsFeature = feature(plan, "Feature with failing after hook");
        assertPassedTree(featureChild(afterFailsFeature, "Setup"));
        assertPassedTree(featureChild(afterFailsFeature, "Functional scenario"));
        assertErrorTree(featureChild(afterFailsFeature, "Failing cleanup"));
        assertThat(afterFailsFeature.result()).contains(Result.ERROR);

        PlanNodeSnapshot snapshot = new PlanNodeSnapshot(plan);
        assertThat(plan.result()).contains(Result.ERROR);
        assertThat(snapshot.getTestCaseResults())
                .isEqualTo(Map.of(Result.FAILED, 1L, Result.SKIPPED, 1L, Result.PASSED, 1L));
        assertThat(snapshot.getChildrenResults()).isEqualTo(Map.of(Result.FAILED, 1L, Result.ERROR, 2L));
    }

    @Test
    public void nodeDurationCoversItsOwnSetUpAndTearDown() {
        long delay = 50;
        LifecycleProbeSteps.delayAt(delay, LifecycleProbeSteps.FailurePoint.values());

        PlanNode plan = run("implemented", Configuration.factory().empty());

        PlanNode feature = feature(plan, "First feature");
        PlanNode scenario = feature.children().filter(node -> node.nodeType() == NodeType.TEST_CASE)
                .findFirst().orElseThrow();
        Duration stepsTime = sumOfChildren(scenario);
        Duration scenarioTime = sumOfChildren(feature);
        Duration featuresTime = sumOfChildren(plan);

        assertThat(scenario.duration().orElseThrow()).isGreaterThanOrEqualTo(stepsTime.plusMillis(2 * delay));
        assertThat(feature.duration().orElseThrow()).isGreaterThanOrEqualTo(scenarioTime.plusMillis(2 * delay));
        assertThat(plan.duration().orElseThrow()).isGreaterThanOrEqualTo(featuresTime.plusMillis(2 * delay));
        Stream.of(plan, feature, scenario).forEach(node -> {
            assertThat(node.startInstant()).isPresent();
            assertThat(node.finishInstant()).isPresent();
            assertThat(node.duration()).contains(Duration.between(
                    node.startInstant().orElseThrow(), node.finishInstant().orElseThrow()
            ));
        });
        assertThat(plan.startInstant().orElseThrow()).isBeforeOrEqualTo(feature.startInstant().orElseThrow());
        assertThat(plan.finishInstant().orElseThrow()).isAfterOrEqualTo(feature.finishInstant().orElseThrow());
        assertThat(feature.finishInstant().orElseThrow()).isAfterOrEqualTo(scenario.finishInstant().orElseThrow());
    }

    private Duration sumOfChildren(
            PlanNode node
    ) {
        return node.children().map(child -> child.duration().orElseThrow()).reduce(Duration.ZERO, Duration::plus);
    }

    private PlanNode run(
            String resourcePath,
            Configuration extraConfiguration
    ) {
        Configuration configuration = Wakamiti.defaultConfiguration().appendFromPairs(
                RESOURCE_TYPES, GherkinResourceType.NAME,
                RESOURCE_PATH, FEATURES_ROOT + resourcePath,
                NON_REGISTERED_STEP_PROVIDERS, LifecycleProbeSteps.class.getName()
        ).append(extraConfiguration);
        Wakamiti wakamiti = Wakamiti.instance();
        PlanNode plan = wakamiti.createPlanFromConfiguration(configuration);
        return wakamiti.executePlan(plan, configuration);
    }

    private Configuration stopOnError() {
        return Configuration.factory().fromPairs(STOP_EXECUTION_ON_ERROR, "true");
    }

    private PlanNode feature(
            PlanNode plan,
            String name
    ) {
        return plan.children()
                .filter(node -> node.nodeType() == NodeType.AGGREGATOR && name.equals(node.name()))
                .findFirst()
                .orElseThrow();
    }

    private PlanNode featureChild(
            PlanNode feature,
            String name
    ) {
        return feature.children()
                .filter(node -> name.equals(node.name()))
                .findFirst()
                .orElseThrow();
    }

    private void assertSkippedTree(
            PlanNode node
    ) {
        assertThat(node.result()).contains(Result.SKIPPED);
        node.descendants().forEach(descendant -> assertThat(descendant.result()).contains(Result.SKIPPED));
    }

    private void assertPassedTree(
            PlanNode node
    ) {
        assertThat(node.result()).contains(Result.PASSED);
        node.descendants().forEach(descendant -> assertThat(descendant.result()).contains(Result.PASSED));
    }

    private void assertFailedTree(
            PlanNode node
    ) {
        assertThat(node.result()).contains(Result.FAILED);
        node.descendants().forEach(descendant -> assertThat(descendant.result()).contains(Result.FAILED));
    }

    private void assertErrorTree(
            PlanNode node
    ) {
        assertThat(node.result()).contains(Result.ERROR);
        node.descendants().forEach(descendant -> assertThat(descendant.result()).contains(Result.ERROR));
    }

    private PlanNode runWithReport(
            Path report,
            Configuration configuration
    ) throws IOException {
        Files.deleteIfExists(report);
        return run("implemented", configuration.appendFromPairs(
                WakamitiConfiguration.GENERATE_OUTPUT_FILE, "true",
                WakamitiConfiguration.OUTPUT_FILE_PATH, report.toString()
        ));
    }

    private PlanNodeSnapshot readReport(
            Path report
    ) throws IOException {
        assertThat(report).isRegularFile();
        return new JsonPlanSerializer().deserialize(Files.readString(report));
    }

    private PlanNodeSnapshot firstScenario(
            PlanNodeSnapshot report
    ) {
        return report.flatten(node -> node.getNodeType() == NodeType.TEST_CASE
                        && "First scenario".equals(node.getName()))
                .findFirst()
                .orElseThrow();
    }

    private void assertFeatureErrorRecorded(
            PlanNodeSnapshot report,
            String expectedMessage,
            String hookMethod
    ) {
        PlanNodeSnapshot feature = report.getChildren().stream()
                .filter(child -> "First feature".equals(child.getName()))
                .findFirst()
                .orElseThrow();
        assertThat(feature.getNodeType()).isEqualTo(NodeType.AGGREGATOR);
        assertLifecycleErrorRecorded(feature, expectedMessage, hookMethod);
        assertLifecycleErrorRecorded(report, expectedMessage, hookMethod);
    }

    private void assertLifecycleErrorRecorded(
            PlanNodeSnapshot node,
            String expectedMessage,
            String hookMethod
    ) {
        assertThat(node.getResult()).isEqualTo(Result.ERROR);
        assertThat(node.getErrorMessage()).isEqualTo(expectedMessage);
        assertThat(node.getErrorTrace()).contains(expectedMessage, "LifecycleProbeSteps." + hookMethod + "(");
    }

    private void assertStepResults(
            PlanNode testCase,
            Result... expectedResults
    ) {
        assertThat(testCase.descendants()
                .filter(node -> node.nodeType() == NodeType.STEP)
                .map(node -> node.result().orElseThrow())
                .toList()).containsExactly(expectedResults);
    }

}
