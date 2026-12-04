/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.launcher;


import static es.iti.wakamiti.core.gherkin.GherkinPlanBuilder.GHERKIN_PROPERTY;
import static es.iti.wakamiti.core.gherkin.GherkinPlanBuilder.GHERKIN_TYPE_FEATURE;

import java.io.PrintStream;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import es.iti.wakamiti.api.event.Event;
import es.iti.wakamiti.api.extensions.EventObserver;
import es.iti.wakamiti.api.plan.NodeType;
import es.iti.wakamiti.api.plan.PlanNodeSnapshot;
import es.iti.wakamiti.api.plan.Result;


/**
 * Renders the launcher execution progress from plan lifecycle events.
 *
 * <p>On an interactive terminal the same line is rewritten in place, once per second so the elapsed time keeps
 * moving. Otherwise (CI, pipes, containers) a new line is printed every time the completion percentage advances and,
 * at least, every {@link #HEARTBEAT}, so long-running scenarios do not look stuck.</p>
 *
 * <p>When the terminal supports it ({@code rich}), the bar is drawn with block characters and colored by outcome;
 * otherwise plain ASCII is used. When the plan finishes, the progress line is replaced by a multi-line summary.</p>
 */
final class LauncherProgressRenderer implements EventObserver, AutoCloseable {

    static final Duration HEARTBEAT = Duration.ofSeconds(15);
    private static final int BAR_WIDTH = 30;
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RED = "\u001B[31m";
    private static final String DIM = "\u001B[2m";
    private static final int PERCENT_BASE = 100;
    private static final int SECONDS_PER_MINUTE = 60;
    private static final int SECONDS_PER_HOUR = 3600;
    private static final double MILLIS_PER_SECOND = 1000d;
    private static final int LABEL_WIDTH = 12;
    private static final Set<String> ACCEPTED_TYPES =
            Set.of(Event.PLAN_RUN_STARTED, Event.NODE_RUN_FINISHED, Event.NODE_RUN_SKIPPED, Event.PLAN_RUN_FINISHED);

    private final PrintStream output;
    private final boolean interactive;
    private final boolean rich;
    private final Map<Result, Long> results = new EnumMap<>(Result.class);
    private long total;
    private long completed;
    private Instant startedAt;
    private Instant lastPrintedAt;
    private int lastPrintedPercentage = -1;
    private int previousLineLength;
    private boolean finished;
    private ScheduledExecutorService ticker;

    /**
     * Creates a renderer.
     *
     * @param output      the stream the progress and the summary are printed to
     * @param interactive whether {@code output} is an interactive terminal (rewrite the same line in place)
     * @param rich        whether colors and block characters can be used
     */
    LauncherProgressRenderer(
            PrintStream output,
            boolean interactive,
            boolean rich
    ) {
        this.output = output;
        this.interactive = interactive;
        this.rich = rich;
    }

    @Override
    public synchronized void eventReceived(
            Event event
    ) {
        if (!(event.data() instanceof PlanNodeSnapshot snapshot)) {
            return;
        }
        if (Event.PLAN_RUN_STARTED.equals(event.type())) {
            start(snapshot, event.instant());
        } else if (Event.NODE_RUN_FINISHED.equals(event.type()) || Event.NODE_RUN_SKIPPED.equals(event.type())) {
            update(snapshot, event.instant());
        } else if (Event.PLAN_RUN_FINISHED.equals(event.type())) {
            finish(snapshot, event.instant());
        }
    }

    @Override
    public boolean acceptType(
            String eventType
    ) {
        return ACCEPTED_TYPES.contains(eventType);
    }

    /**
     * Refreshes the progress if it is due: always on an interactive terminal (to update the elapsed time),
     * after {@link #HEARTBEAT} without output otherwise.
     */
    synchronized void tick(
            Instant now
    ) {
        if (startedAt == null || finished) {
            return;
        }
        if (interactive || Duration.between(lastPrintedAt, now).compareTo(HEARTBEAT) >= 0) {
            render(now);
        }
    }

    /**
     * Prints a message (a warning or an error, for instance) without breaking the progress. On an interactive
     * terminal the progress line is erased, the message is printed in its place and the progress is drawn again on
     * the next line.
     *
     * @param message the text to print
     */
    synchronized void printAbove(
            String message
    ) {
        printAbove(message, Instant.now());
    }

    synchronized void printAbove(
            String message,
            Instant now
    ) {
        if (interactive && !finished && previousLineLength > 0) {
            output.print('\r' + " ".repeat(previousLineLength) + '\r');
            previousLineLength = 0;
            output.println(message);
            render(now);
        } else {
            output.println(message);
            output.flush();
        }
    }

    @Override
    public synchronized void close() {
        if (ticker != null) {
            ticker.shutdownNow();
            ticker = null;
        }
    }

    private void start(
            PlanNodeSnapshot plan,
            Instant instant
    ) {
        total = countTestCases(plan);
        completed = 0;
        startedAt = instant;
        render(instant);
        ticker = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "wakamiti-progress");
            thread.setDaemon(true);
            return thread;
        });
        ticker.scheduleAtFixedRate(() -> tick(Instant.now()), 1, 1, TimeUnit.SECONDS);
    }

    private void update(
            PlanNodeSnapshot node,
            Instant instant
    ) {
        if (node.getNodeType() != NodeType.TEST_CASE || node.getResult() == null) {
            return;
        }
        completed++;
        results.merge(node.getResult(), 1L, Long::sum);
        if (interactive || percentage() != lastPrintedPercentage) {
            render(instant);
        }
    }

    private void finish(
            PlanNodeSnapshot plan,
            Instant instant
    ) {
        Map<Result, Long> finalResults = plan.getTestCaseResults();
        if (finalResults != null) {
            results.clear();
            results.putAll(finalResults);
            completed = finalResults.values().stream().mapToLong(Long::longValue).sum();
        }
        total = Math.max(total, completed);
        finished = true;
        close();
        renderSummary(instant, plan);
    }

    private long countTestCases(
            PlanNodeSnapshot node
    ) {
        if (node.getNodeType() == NodeType.TEST_CASE) {
            return 1;
        }
        List<PlanNodeSnapshot> children = node.getChildren();
        return children == null ? 0 : children.stream().mapToLong(this::countTestCases).sum();
    }

    /**
     * Prints the current progress line.
     */
    private void render(
            Instant instant
    ) {
        String line = progressLine(instant);
        if (interactive) {
            output.print('\r');
            output.print(line);
            int visible = visibleLength(line);
            if (previousLineLength > visible) {
                output.print(" ".repeat(previousLineLength - visible));
            }
            previousLineLength = visible;
        } else {
            output.println(line);
        }
        output.flush();
        lastPrintedPercentage = percentage();
        lastPrintedAt = instant;
    }

    /**
     * Replaces the progress line with the final summary of the execution: result of the plan, features and
     * scenarios per result, and execution time.
     */
    private void renderSummary(
            Instant instant,
            PlanNodeSnapshot plan
    ) {
        if (interactive) {
            output.print('\r' + " ".repeat(previousLineLength) + '\r');
        }
        Result outcome = plan.getResult();
        String title = outcome == null ? "Test Plan finished" : "Test Plan " + outcome.name();
        output.println(style(outcome == null ? BOLD : color(outcome), style(BOLD, title)));

        Map<Result, Long> features = new EnumMap<>(Result.class);
        countFeatures(plan, features);
        long featureTotal = features.values().stream().mapToLong(Long::longValue).sum();
        int width = String.valueOf(Math.max(featureTotal, total)).length();
        if (featureTotal > 0) {
            output.println(summaryLine("Features:", featureTotal, features, width));
        }
        output.println(summaryLine("Scenarios:", total, results, width));
        output.println("  " + String.format("%-" + LABEL_WIDTH + "s", "Time:") + duration(Duration.between(startedAt, instant)));
        output.flush();
    }

    private static void countFeatures(
            PlanNodeSnapshot node,
            Map<Result, Long> counts
    ) {
        Map<String, String> properties = node.getProperties();
        if (properties != null && GHERKIN_TYPE_FEATURE.equals(properties.get(GHERKIN_PROPERTY))) {
            if (node.getResult() != null) {
                counts.merge(node.getResult(), 1L, Long::sum);
            }
        } else if (node.getChildren() != null) {
            node.getChildren().forEach(child -> countFeatures(child, counts));
        }
    }

    private String summaryLine(
            String label,
            long total,
            Map<Result, Long> counts,
            int width
    ) {
        return "  " + String.format("%-" + LABEL_WIDTH + "s%" + width + "d   %s", label, total, breakdown(counts));
    }

    private static String duration(
            Duration duration
    ) {
        long millis = Math.max(0, duration.toMillis());
        long seconds = (long) (millis / MILLIS_PER_SECOND);
        if (seconds < SECONDS_PER_MINUTE) {
            return String.format(Locale.ROOT, "%.3f s", millis / MILLIS_PER_SECOND);
        }
        if (seconds < SECONDS_PER_HOUR) {
            return String.format("%d min %02d s", seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE);
        }
        return String.format("%d h %02d min", seconds / SECONDS_PER_HOUR, seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE);
    }

    private int percentage() {
        return total == 0 ? PERCENT_BASE : (int) (completed * PERCENT_BASE / total);
    }

    private String progressLine(
            Instant instant
    ) {
        int percentage = percentage();
        return String.format(
                "Progress %s %3d%% | %d/%d | %s | %s",
                bar(percentage),
                percentage,
                completed,
                total,
                breakdown(results),
                elapsed(instant)
        );
    }

    private String bar(
            int percentage
    ) {
        int filled = percentage * BAR_WIDTH / PERCENT_BASE;
        if (!rich) {
            return "[" + "#".repeat(filled) + "-".repeat(BAR_WIDTH - filled) + "]";
        }
        return style(barColor(), "\u2588".repeat(filled)) + style(DIM, "\u2591".repeat(BAR_WIDTH - filled));
    }

    private String barColor() {
        if (count(Result.FAILED) + count(Result.ERROR) > 0) {
            return RED;
        }
        return completed > count(Result.PASSED) ? YELLOW : GREEN;
    }

    private static String color(
            Result result
    ) {
        return switch (result) {
            case PASSED -> GREEN;
            case FAILED, ERROR -> RED;
            default -> YELLOW;
        };
    }

    private String style(
            String code,
            String text
    ) {
        return rich ? code + text + RESET : text;
    }

    private static int visibleLength(
            String text
    ) {
        return text.replaceAll("\u001B\\[[0-9;]*m", "").length();
    }

    /**
     * Counts per result in severity order: only those above zero, except {@code passed}, which is always shown.
     */
    private String breakdown(
            Map<Result, Long> counts
    ) {
        StringJoiner joiner = new StringJoiner(" | ");
        for (Result result : Result.values()) {
            long count = counts.getOrDefault(result, 0L);
            if (count > 0 || result.isPassed()) {
                joiner.add(style(color(result), result.label() + " " + count));
            }
        }
        return joiner.toString();
    }

    private long count(
            Result result
    ) {
        return results.getOrDefault(result, 0L);
    }

    private String elapsed(
            Instant instant
    ) {
        long seconds = startedAt == null ? 0 : Math.max(0, Duration.between(startedAt, instant).toSeconds());
        if (seconds >= SECONDS_PER_HOUR) {
            return String.format(
                    "%d:%02d:%02d",
                    seconds / SECONDS_PER_HOUR,
                    seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE,
                    seconds % SECONDS_PER_MINUTE
            );
        }
        return String.format("%02d:%02d", seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE);
    }

}
