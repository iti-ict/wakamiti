/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.api.model;


import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import org.junit.Before;
import org.junit.Test;

import es.iti.wakamiti.api.plan.NodeType;
import es.iti.wakamiti.api.plan.PlanNode;
import es.iti.wakamiti.api.plan.Result;


public class ExecutableTreeNodeTest {

    private PlanNode plan;

    @Before
    public void setup() {
        List<PlanNode> children = new LinkedList<>();

        for (int i = 0; i < 5; i++) {
            PlanNode child = new PlanNode(NodeType.STEP, new ArrayList<>());
            child.prepareExecution().markStarted(Instant.parse("2018-11-30T18:00:24.00Z").plusSeconds(60 * i));
            child.prepareExecution().markFinished(Instant.parse("2018-11-30T18:00:24.00Z").plusSeconds(60 * (i + 1)), Result.PASSED);
            children.add(child);
        }

        plan = new PlanNode(NodeType.TEST_CASE, children);
    }

    @Test
    public void testDuration() {
        Optional<Duration> result = plan.duration();

        assertThat(result).isPresent();
        assertThat(result.get().toMinutes()).isEqualTo(5);
    }

    @Test
    public void testDurationIncludesOwnPreparationAndCleanup() {
        Instant base = Instant.parse("2018-11-30T18:00:24.00Z");
        plan.prepareExecution().markStarted(base.minusSeconds(30));
        plan.prepareExecution().markFinished(base.plusSeconds(60 * 5 + 30), Result.PASSED);

        assertThat(plan.startInstant()).contains(base.minusSeconds(30));
        assertThat(plan.finishInstant()).contains(base.plusSeconds(60 * 5 + 30));
        assertThat(plan.duration()).contains(Duration.ofSeconds(60 * 5 + 60));
    }

    @Test
    public void testDurationIsNotSummedForOverlappingChildren() {
        Instant base = Instant.parse("2018-11-30T18:00:24.00Z");
        List<PlanNode> children = new LinkedList<>();
        for (int i = 0; i < 2; i++) {
            PlanNode child = new PlanNode(NodeType.STEP, new ArrayList<>());
            child.prepareExecution().markStarted(base);
            child.prepareExecution().markFinished(base.plusSeconds(60), Result.PASSED);
            children.add(child);
        }

        assertThat(new PlanNode(NodeType.TEST_CASE, children).duration()).contains(Duration.ofSeconds(60));
    }

}
