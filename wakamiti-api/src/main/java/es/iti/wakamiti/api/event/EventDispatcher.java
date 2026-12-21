/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.api.event;


import java.time.Clock;
import java.util.concurrent.CopyOnWriteArraySet;

import org.slf4j.Logger;

import es.iti.wakamiti.api.extensions.Contributor;
import es.iti.wakamiti.api.extensions.EventObserver;
import es.iti.wakamiti.api.util.WakamitiLogger;


/**
 * Dispatches runtime events to registered {@link EventObserver observers}.
 * <p>
 * Observers are stored in a {@link CopyOnWriteArraySet}, so registration is
 * thread-safe and iteration is snapshot-based. Event delivery is synchronous:
 * observers are invoked in iteration order in the publisher thread.
 * </p>
 */
public class EventDispatcher {

    private static final Logger LOGGER = WakamitiLogger.forClass(EventDispatcher.class);

    private final CopyOnWriteArraySet<EventObserver> observers = new CopyOnWriteArraySet<>();
    private final CopyOnWriteArraySet<DispatchListener> listeners = new CopyOnWriteArraySet<>();
    private final Clock clock = Clock.systemUTC();

    /**
     * Adds an {@link EventObserver} to the list of observers.
     *
     * @param observer The observer to add.
     */
    public void addObserver(
            EventObserver observer
    ) {
        this.observers.add(observer);
    }

    /**
     * Removes an {@link EventObserver} from the list of observers.
     *
     * @param observer The observer to remove.
     */
    public void removeObserver(
            EventObserver observer
    ) {
        this.observers.remove(observer);
    }

    /**
     * Adds a {@link DispatchListener} that is notified before and after each observer handles an event.
     *
     * @param listener The listener to add.
     */
    public void addListener(
            DispatchListener listener
    ) {
        this.listeners.add(listener);
    }

    /**
     * Removes a {@link DispatchListener}.
     *
     * @param listener The listener to remove.
     */
    public void removeListener(
            DispatchListener listener
    ) {
        this.listeners.remove(listener);
    }

    /**
     * Notifies the listeners that a contributor is about to start its work. Observers are notified by the
     * dispatcher itself; this is for work that is not triggered by an event, such as generating a report.
     * Every call must be followed by {@link #notifyFinished}, also if the work fails.
     *
     * @param contributor the contributor that is about to run
     * @param eventType   type of the event that triggers the work, or {@code null} if there is none
     */
    public void notifyStarted(
            Contributor contributor,
            String eventType
    ) {
        for (DispatchListener listener : this.listeners) {
            try {
                listener.started(contributor, eventType);
            } catch (RuntimeException e) {
                LOGGER.warn("Dispatch listener failed: {}", e.getMessage(), e);
            }
        }
    }

    /**
     * Notifies the listeners that a contributor has finished its work.
     *
     * @param contributor the contributor that ran
     * @param eventType   type of the event that triggered the work, or {@code null} if there was none
     * @see #notifyStarted
     */
    public void notifyFinished(
            Contributor contributor,
            String eventType
    ) {
        for (DispatchListener listener : this.listeners) {
            try {
                listener.finished(contributor, eventType);
            } catch (RuntimeException e) {
                LOGGER.warn("Dispatch listener failed: {}", e.getMessage(), e);
            }
        }
    }

    /**
     * Publishes an event to observers that accept its type.
     * <p>
     * If one observer throws an exception, dispatch stops immediately and the
     * exception propagates to the caller. The {@link DispatchListener listeners}
     * are notified before and after each observer that handles the event.
     * </p>
     *
     * @param type event type identifier
     * @param data event payload, or {@code null}
     */
    public void publishEvent(
            String type,
            Object data
    ) {
        Event event = new Event(type, clock.instant(), data);
        for (EventObserver observer : this.observers) {
            if (observer.acceptType(type)) {
                notifyStarted(observer, type);
                try {
                    observer.eventReceived(event);
                } finally {
                    notifyFinished(observer, type);
                }
            }
        }
    }

    /**
     * Gets an Iterable containing all registered observers.
     *
     * @return An Iterable of {@link EventObserver} instances.
     */
    public Iterable<EventObserver> observers() {
        return observers;
    }

}
