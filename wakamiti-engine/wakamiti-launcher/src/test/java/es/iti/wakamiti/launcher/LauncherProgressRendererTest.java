/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.launcher;


import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import es.iti.commons.jext.Extension;
import es.iti.wakamiti.api.event.Event;
import es.iti.wakamiti.api.extensions.Contributor;
import es.iti.wakamiti.api.plan.NodeType;
import es.iti.wakamiti.api.plan.PlanNodeSnapshot;
import es.iti.wakamiti.api.plan.Result;


public class LauncherProgressRendererTest {

    @Test
    public void testInteractiveProgressShowsOnlyTestCaseResults() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), true, true);
        PlanNodeSnapshot passed = snapshot(NodeType.TEST_CASE, Result.PASSED, List.of(), null);
        PlanNodeSnapshot failed = snapshot(NodeType.TEST_CASE, Result.FAILED, List.of(), null);
        PlanNodeSnapshot hook = snapshot(NodeType.LIFECYCLE_HOOK, Result.PASSED, List.of(), null);
        PlanNodeSnapshot step = snapshot(NodeType.STEP, Result.PASSED, List.of(), null);
        PlanNodeSnapshot plan = snapshot(
                NodeType.AGGREGATOR,
                Result.FAILED,
                List.of(passed, failed, hook, step),
                Map.of(Result.PASSED, 1L, Result.FAILED, 1L)
        );

        renderer.eventReceived(event(Event.PLAN_RUN_STARTED, plan, 0));
        renderer.eventReceived(event(Event.NODE_RUN_FINISHED, hook, 1));
        renderer.eventReceived(event(Event.NODE_RUN_FINISHED, step, 1));
        renderer.eventReceived(event(Event.NODE_RUN_FINISHED, passed, 1));
        renderer.eventReceived(event(Event.NODE_RUN_FINISHED, failed, 2));
        renderer.eventReceived(event(Event.PLAN_RUN_FINISHED, plan, 2));

        String output = bytes.toString();
        assertThat(output)
                .contains("0/2", "1/2", "2/2", "passed 1", "failed 1")
                .contains("\r", "\u2588", "\u001B[31m")
                .contains("Test Plan FAILED")
                .endsWith(System.lineSeparator());
    }

    @Test
    public void testPlainProgressHasNoAnsiAndCompletesSkippedTestCases() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), false, false);
        PlanNodeSnapshot passed = snapshot(NodeType.TEST_CASE, Result.PASSED, List.of(), null);
        PlanNodeSnapshot skipped = snapshot(NodeType.TEST_CASE, Result.SKIPPED, List.of(), null);
        PlanNodeSnapshot plan = snapshot(
                NodeType.AGGREGATOR,
                Result.FAILED,
                List.of(passed, skipped),
                Map.of(Result.PASSED, 1L, Result.SKIPPED, 1L)
        );

        renderer.eventReceived(event(Event.PLAN_RUN_STARTED, plan, 0));
        renderer.eventReceived(event(Event.NODE_RUN_FINISHED, passed, 1));
        renderer.eventReceived(event(Event.PLAN_RUN_FINISHED, plan, 2));

        String output = bytes.toString();
        assertThat(output)
                .contains("Progress", "1/2", "Test Plan FAILED", "Scenarios:", "skipped 1")
                .doesNotContain("\u001B", "\u2588");
    }

    @Test
    public void testPlainProgressPrintsOnlyWhenPercentageAdvancesOrHeartbeatIsDue() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), false, false);
        PlanNodeSnapshot first = snapshot(NodeType.TEST_CASE, Result.PASSED, List.of(), null);
        PlanNodeSnapshot second = snapshot(NodeType.TEST_CASE, Result.PASSED, List.of(), null);
        PlanNodeSnapshot plan = snapshot(
                NodeType.AGGREGATOR,
                Result.PASSED,
                List.of(first, second),
                Map.of(Result.PASSED, 2L)
        );

        renderer.eventReceived(event(Event.PLAN_RUN_STARTED, plan, 0));
        renderer.tick(Instant.ofEpochSecond(14));
        assertThat(lines(bytes)).hasSize(1);

        renderer.tick(Instant.ofEpochSecond(15));
        assertThat(lines(bytes)).hasSize(2);
        assertThat(lines(bytes).get(1)).contains("0/2").endsWith("00:15");

        renderer.eventReceived(event(Event.NODE_RUN_FINISHED, first, 16));
        renderer.eventReceived(event(Event.PLAN_RUN_FINISHED, plan, 17));
        renderer.close();

        assertThat(lines(bytes).get(2)).contains("1/2", " 50%");
        assertThat(lines(bytes).subList(3, lines(bytes).size())).containsExactly(
                "Test Plan PASSED",
                "  Scenarios:  2   passed 2",
                "  Time:       17.000 s"
        );
    }

    @Test
    public void testOnlyNonZeroResultsAreShownExceptPassed() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), false, false);
        PlanNodeSnapshot notImplemented = snapshot(NodeType.TEST_CASE, Result.NOT_IMPLEMENTED, List.of(), null);
        PlanNodeSnapshot plan = snapshot(
                NodeType.AGGREGATOR,
                Result.NOT_IMPLEMENTED,
                List.of(notImplemented),
                Map.of(Result.NOT_IMPLEMENTED, 1L)
        );

        renderer.eventReceived(event(Event.PLAN_RUN_STARTED, plan, 0));
        renderer.eventReceived(event(Event.NODE_RUN_FINISHED, notImplemented, 1));

        assertThat(lines(bytes)).hasSize(2);
        assertThat(lines(bytes).get(0)).contains("| passed 0 |").doesNotContain("failed", "error");
        assertThat(lines(bytes).get(1)).contains("| passed 0 | not implemented 1 |");
    }

    @Test
    public void testInteractiveTickRefreshesElapsedTime() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), true, false);
        PlanNodeSnapshot test = snapshot(NodeType.TEST_CASE, Result.PASSED, List.of(), null);
        PlanNodeSnapshot plan = snapshot(NodeType.AGGREGATOR, Result.PASSED, List.of(test), Map.of(Result.PASSED, 1L));

        renderer.eventReceived(event(Event.PLAN_RUN_STARTED, plan, 0));
        renderer.tick(Instant.ofEpochSecond(3));
        renderer.close();

        assertThat(bytes.toString()).contains("00:00", "\r", "00:03");
    }

    @Test
    public void testMessageIsPrintedInPlaceOfTheProgressAndTheProgressContinuesBelow() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), true, false);
        PlanNodeSnapshot test = snapshot(NodeType.TEST_CASE, Result.PASSED, List.of(), null);
        PlanNodeSnapshot plan = snapshot(NodeType.AGGREGATOR, Result.PASSED, List.of(test), Map.of(Result.PASSED, 1L));

        renderer.eventReceived(event(Event.PLAN_RUN_STARTED, plan, 0));
        renderer.printAbove("Something went wrong", Instant.ofEpochSecond(1));
        renderer.tick(Instant.ofEpochSecond(2));
        renderer.close();

        List<String> rows = screenRows(bytes.toString());
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0)).isEqualTo("Something went wrong");
        assertThat(rows.get(1)).startsWith("Progress").contains("0/1", "00:02");
    }

    @Test
    public void testConsecutiveMessagesLeaveASingleProgressLineAtTheBottom() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), true, false);
        PlanNodeSnapshot test = snapshot(NodeType.TEST_CASE, Result.PASSED, List.of(), null);
        PlanNodeSnapshot plan = snapshot(NodeType.AGGREGATOR, Result.PASSED, List.of(test), Map.of(Result.PASSED, 1L));

        renderer.eventReceived(event(Event.PLAN_RUN_STARTED, plan, 0));
        renderer.printAbove("First warning", Instant.ofEpochSecond(1));
        renderer.printAbove("Second error", Instant.ofEpochSecond(2));
        renderer.close();

        List<String> rows = screenRows(bytes.toString());
        assertThat(rows).hasSize(3);
        assertThat(rows.subList(0, 2)).containsExactly("First warning", "Second error");
        assertThat(rows.get(2)).startsWith("Progress").endsWith("00:02");
    }

    @Test
    public void testMessageIsPrintedAsIsWhenThereIsNoInteractiveProgress() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), false, false);
        PlanNodeSnapshot plan = snapshot(NodeType.AGGREGATOR, Result.PASSED, List.of(), Map.of(Result.PASSED, 1L));

        renderer.printAbove("Before the plan");
        renderer.eventReceived(event(Event.PLAN_RUN_STARTED, plan, 0));
        renderer.printAbove("During the plan");
        renderer.eventReceived(event(Event.PLAN_RUN_FINISHED, plan, 1));
        renderer.printAbove("After the plan");

        assertThat(lines(bytes)).startsWith("Before the plan").contains("During the plan").endsWith("After the plan");
        assertThat(lines(bytes).get(1)).startsWith("Progress");
    }

    @Test
    public void testSkippedTestCasesAdvanceProgress() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), false, false);
        PlanNodeSnapshot failed = snapshot(NodeType.TEST_CASE, Result.ERROR, List.of(), null);
        PlanNodeSnapshot skipped = snapshot(NodeType.TEST_CASE, Result.SKIPPED, List.of(), null);
        PlanNodeSnapshot plan = snapshot(
                NodeType.AGGREGATOR,
                Result.ERROR,
                List.of(failed, skipped),
                Map.of(Result.ERROR, 1L, Result.SKIPPED, 1L)
        );

        renderer.eventReceived(event(Event.PLAN_RUN_STARTED, plan, 0));
        renderer.eventReceived(event(Event.NODE_RUN_FINISHED, failed, 1));
        renderer.eventReceived(event(Event.NODE_RUN_SKIPPED, skipped, 1));

        assertThat(lines(bytes)).hasSize(3);
        assertThat(lines(bytes).get(2)).contains("2/2", "skipped 1", "error 1");
    }

    @Test
    public void testFinalSummaryShowsFeaturesScenariosAndTime() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), true, false);
        PlanNodeSnapshot passedFeature = feature(Result.PASSED);
        PlanNodeSnapshot errorFeature = feature(Result.ERROR);
        PlanNodeSnapshot plan = snapshot(
                NodeType.AGGREGATOR,
                Result.ERROR,
                List.of(passedFeature, errorFeature),
                Map.of(Result.PASSED, 1L, Result.NOT_IMPLEMENTED, 1L, Result.FAILED, 1L, Result.ERROR, 1L)
        );

        renderer.eventReceived(new Event(Event.PLAN_RUN_STARTED, Instant.ofEpochMilli(0), plan));
        renderer.eventReceived(new Event(Event.PLAN_RUN_FINISHED, Instant.ofEpochMilli(6733), plan));

        String output = bytes.toString();
        assertThat(output.substring(output.indexOf("Test Plan")).lines().toList()).containsExactly(
                "Test Plan ERROR",
                "  Features:   2   passed 1 | error 1",
                "  Scenarios:  4   passed 1 | not implemented 1 | failed 1 | error 1",
                "  Time:       6.733 s"
        );
    }

    @Test
    public void testSummaryTimeIsHumanizedForLongExecutions() {
        assertThat(summaryTime(75)).isEqualTo("1 min 15 s");
        assertThat(summaryTime(3720)).isEqualTo("1 h 02 min");
    }

    private static String summaryTime(
            long seconds
    ) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), false, false);
        PlanNodeSnapshot plan = snapshot(NodeType.AGGREGATOR, Result.PASSED, List.of(), Map.of(Result.PASSED, 1L));
        renderer.eventReceived(event(Event.PLAN_RUN_STARTED, plan, 0));
        renderer.eventReceived(event(Event.PLAN_RUN_FINISHED, plan, seconds));
        return lines(bytes).stream().filter(l -> l.startsWith("  Time:")).findFirst().orElseThrow()
                .substring("  Time:".length()).trim();
    }

    private static PlanNodeSnapshot feature(
            Result result
    ) {
        PlanNodeSnapshot feature = snapshot(NodeType.AGGREGATOR, result, List.of(), null);
        when(feature.getProperties()).thenReturn(Map.of("gherkinType", "feature"));
        return feature;
    }

    @Test
    public void testTaskThatFinishesBeforeBeingShownLeavesNoOutput() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), true, false);
        Contributor reporter = contributor("html-report");

        renderer.startTask(reporter, null);
        renderer.finished(reporter, null);
        renderer.showTask(reporter);

        assertThat(bytes.toString()).isEmpty();
    }

    @Test
    public void testInteractiveTaskIsShownOnceAndErasedWhenItFinishes() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), true, false);
        Contributor observer = contributor("jacoco-reporter");

        renderer.startTask(observer, Event.AFTER_WRITE_OUTPUT_FILES);
        renderer.showTask(observer);
        renderer.showTask(observer);

        assertThat(screenRows(bytes.toString())).containsExactly("Running jacoco-reporter...");
        assertThat(bytes.toString()).containsOnlyOnce("Running jacoco-reporter...");

        renderer.finished(observer, Event.AFTER_WRITE_OUTPUT_FILES);

        assertThat(screenRows(bytes.toString())).containsExactly("");
    }

    @Test
    public void testPlainTaskPrintsOneLineAndNeverRepeatsIt() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), false, false);
        Contributor reporter = contributor("html-report");

        renderer.startTask(reporter, null);
        renderer.showTask(reporter);
        renderer.showTask(reporter);
        renderer.finished(reporter, null);

        assertThat(lines(bytes)).containsExactly("Running html-report...");
        assertThat(bytes.toString()).doesNotContainPattern("\r(?!\n)");
    }

    @Test
    public void testOnlyTheOutputFilesEventsAndTheReportersAreShown() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), false, false);
        Contributor perScenario = contributor("per-scenario");
        Contributor before = contributor("before");

        renderer.startTask(perScenario, Event.NODE_RUN_FINISHED);
        renderer.showTask(perScenario);
        renderer.finished(perScenario, Event.NODE_RUN_FINISHED);
        renderer.startTask(before, Event.BEFORE_WRITE_OUTPUT_FILES);
        renderer.showTask(before);
        renderer.finished(before, Event.BEFORE_WRITE_OUTPUT_FILES);
        renderer.startTask(renderer, Event.AFTER_WRITE_OUTPUT_FILES);
        renderer.showTask(renderer);

        assertThat(lines(bytes)).containsExactly("Running before...");
    }

    @Test
    public void testFinishingAnotherContributorDoesNotEndTheRunningTask() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), true, false);
        Contributor running = contributor("slow");

        renderer.startTask(running, null);
        renderer.showTask(running);
        renderer.finished(contributor("other"), null);

        assertThat(screenRows(bytes.toString())).containsExactly("Running slow...");
    }

    @Test
    public void testMessagesDuringATaskArePrintedAboveItAndTheTaskIsDrawnAgain() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), true, false);
        Contributor reporter = contributor("html-report");

        renderer.startTask(reporter, null);
        renderer.showTask(reporter);
        renderer.printAbove("A warning", Instant.ofEpochSecond(4));

        assertThat(screenRows(bytes.toString())).containsExactly("A warning", "Running html-report...");
    }

    @Test
    public void testTaskAfterThePlanKeepsTheSummaryAndDrawsBelowIt() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        LauncherProgressRenderer renderer = new LauncherProgressRenderer(new PrintStream(bytes), true, false);
        PlanNodeSnapshot passed = snapshot(NodeType.TEST_CASE, Result.PASSED, List.of(), null);
        PlanNodeSnapshot plan = snapshot(NodeType.AGGREGATOR, Result.PASSED, List.of(passed), Map.of(Result.PASSED, 1L));
        Contributor reporter = contributor("jacoco-reporter");

        renderer.eventReceived(event(Event.PLAN_RUN_STARTED, plan, 0));
        renderer.eventReceived(event(Event.NODE_RUN_FINISHED, passed, 1));
        renderer.eventReceived(event(Event.PLAN_RUN_FINISHED, plan, 2));
        renderer.startTask(reporter, Event.AFTER_WRITE_OUTPUT_FILES);
        renderer.showTask(reporter);

        List<String> shown = screenRows(bytes.toString());
        assertThat(shown).anyMatch(row -> row.startsWith("Test Plan PASSED"));
        assertThat(shown).anyMatch(row -> row.contains("Scenarios:"));
        assertThat(shown).last().isEqualTo("Running jacoco-reporter...");

        renderer.finished(reporter, Event.AFTER_WRITE_OUTPUT_FILES);

        assertThat(screenRows(bytes.toString())).anyMatch(row -> row.contains("Scenarios:"))
                .last().isEqualTo("");
    }

    private static Contributor contributor(
            String name
    ) {
        Extension extension = mock(Extension.class);
        when(extension.name()).thenReturn(name);
        Contributor contributor = mock(Contributor.class);
        when(contributor.extensionMetadata()).thenReturn(extension);
        return contributor;
    }

    private static List<String> lines(
            ByteArrayOutputStream bytes
    ) {
        return bytes.toString().lines().toList();
    }

    /**
     * Minimal terminal emulation: {@code \r} returns to the start of the row (overwriting what is there) and
     * {@code \n} moves to a new row.
     */
    private static List<String> screenRows(
            String output
    ) {
        List<StringBuilder> rows = new ArrayList<>(List.of(new StringBuilder()));
        int column = 0;
        for (char c : output.toCharArray()) {
            StringBuilder row = rows.get(rows.size() - 1);
            if (c == '\r') {
                column = 0;
            } else if (c == '\n') {
                rows.add(new StringBuilder());
                column = 0;
            } else {
                if (column < row.length()) {
                    row.setCharAt(column, c);
                } else {
                    row.append(c);
                }
                column++;
            }
        }
        return rows.stream().map(row -> row.toString().stripTrailing()).toList();
    }

    private static Event event(
            String type,
            PlanNodeSnapshot snapshot,
            long seconds
    ) {
        return new Event(type, Instant.ofEpochSecond(seconds), snapshot);
    }

    private static PlanNodeSnapshot snapshot(
            NodeType type,
            Result result,
            List<PlanNodeSnapshot> children,
            Map<Result, Long> testCaseResults
    ) {
        PlanNodeSnapshot snapshot = mock(PlanNodeSnapshot.class);
        when(snapshot.getNodeType()).thenReturn(type);
        when(snapshot.getResult()).thenReturn(result);
        when(snapshot.getChildren()).thenReturn(children);
        when(snapshot.getTestCaseResults()).thenReturn(testCaseResults);
        return snapshot;
    }

}
