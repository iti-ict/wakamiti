/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.api.event;


import es.iti.wakamiti.api.extensions.Contributor;


/**
 * Follows the work done by the contributors that react to the execution: the
 * {@link es.iti.wakamiti.api.extensions.EventObserver observers} handling an event and the
 * {@link es.iti.wakamiti.api.extensions.Reporter reporters} generating a report.
 * <p>
 * It is notified right before and right after each contributor does its work, in the thread that does it, so a
 * tool can tell what is running at any moment and for how long. It is not an event observer: it is not notified
 * through the events, so it never receives its own notifications nor changes what the observers receive.
 * </p>
 * <p>
 * Implementations must return quickly and should not throw; an exception thrown by a listener is logged and
 * ignored.
 * </p>
 */
public interface DispatchListener {

    /**
     * Called right before a contributor starts its work.
     *
     * @param contributor the observer or reporter about to run
     * @param eventType   type of the event the observer is about to handle, or {@code null} when the work is not
     *                    triggered by an event, as it happens with the reporters
     */
    void started(
            Contributor contributor,
            String eventType
    );

    /**
     * Called right after a contributor finishes its work, also when it fails.
     *
     * @param contributor the observer or reporter that ran
     * @param eventType   type of the event the observer handled, or {@code null} when the work was not
     *                    triggered by an event
     */
    void finished(
            Contributor contributor,
            String eventType
    );

}
