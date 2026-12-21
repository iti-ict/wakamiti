/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.api.event;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import es.iti.wakamiti.api.extensions.Contributor;
import es.iti.wakamiti.api.extensions.EventObserver;


public class EventDispatcherTest {

    private final List<String> trace = new ArrayList<>();

    @Test
    public void listenersAreNotifiedBeforeAndAfterEachObserverThatAcceptsTheEvent() {
        EventDispatcher dispatcher = new EventDispatcher();
        dispatcher.addListener(listener());
        dispatcher.addObserver(observer("first", true, null));
        dispatcher.addObserver(observer("second", true, null));

        dispatcher.publishEvent("TYPE", null);

        assertThat(trace).containsExactly(
                "started first TYPE", "handled first", "finished first TYPE",
                "started second TYPE", "handled second", "finished second TYPE"
        );
    }

    @Test
    public void listenersAreNotNotifiedForObserversThatDoNotAcceptTheEvent() {
        EventDispatcher dispatcher = new EventDispatcher();
        dispatcher.addListener(listener());
        dispatcher.addObserver(observer("ignored", false, null));

        dispatcher.publishEvent("TYPE", null);

        assertThat(trace).isEmpty();
    }

    @Test
    public void listenersAreNotifiedWhenAnObserverFailsAndTheFailurePropagates() {
        EventDispatcher dispatcher = new EventDispatcher();
        dispatcher.addListener(listener());
        dispatcher.addObserver(observer("failing", true, new IllegalStateException("boom")));
        dispatcher.addObserver(observer("next", true, null));

        assertThatThrownBy(() -> dispatcher.publishEvent("TYPE", null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("boom");

        assertThat(trace).containsExactly("started failing TYPE", "handled failing", "finished failing TYPE");
    }

    @Test
    public void removedListenersAreNoLongerNotified() {
        EventDispatcher dispatcher = new EventDispatcher();
        DispatchListener listener = listener();
        dispatcher.addListener(listener);
        dispatcher.addObserver(observer("observer", true, null));
        dispatcher.removeListener(listener);

        dispatcher.publishEvent("TYPE", null);

        assertThat(trace).containsExactly("handled observer");
    }

    @Test
    public void aFailingListenerDoesNotBreakTheDispatchNorTheOtherListeners() {
        EventDispatcher dispatcher = new EventDispatcher();
        dispatcher.addListener(new DispatchListener() {

            @Override
            public void started(
                    Contributor contributor,
                    String eventType
            ) {
                throw new IllegalStateException("listener failure");
            }

            @Override
            public void finished(
                    Contributor contributor,
                    String eventType
            ) {
                throw new IllegalStateException("listener failure");
            }
        });
        dispatcher.addListener(listener());
        dispatcher.addObserver(observer("observer", true, null));

        dispatcher.publishEvent("TYPE", null);

        assertThat(trace).containsExactly("started observer TYPE", "handled observer", "finished observer TYPE");
    }

    @Test
    public void workNotTriggeredByAnEventCanBeNotifiedWithoutEventType() {
        EventDispatcher dispatcher = new EventDispatcher();
        dispatcher.addListener(listener());
        Contributor reporter = new Contributor() {

            @Override
            public String info() {
                return "reporter";
            }
        };

        dispatcher.notifyStarted(reporter, null);
        dispatcher.notifyFinished(reporter, null);

        assertThat(trace).containsExactly("started reporter null", "finished reporter null");
    }

    private DispatchListener listener() {
        return new DispatchListener() {

            @Override
            public void started(
                    Contributor contributor,
                    String eventType
            ) {
                trace.add("started " + contributor.info() + " " + eventType);
            }

            @Override
            public void finished(
                    Contributor contributor,
                    String eventType
            ) {
                trace.add("finished " + contributor.info() + " " + eventType);
            }
        };
    }

    private EventObserver observer(
            String name,
            boolean accepts,
            RuntimeException failure
    ) {
        return new EventObserver() {

            @Override
            public String info() {
                return name;
            }

            @Override
            public void eventReceived(
                    Event event
            ) {
                trace.add("handled " + name);
                if (failure != null) {
                    throw failure;
                }
            }

            @Override
            public boolean acceptType(
                    String eventType
            ) {
                return accepts;
            }
        };
    }

}
