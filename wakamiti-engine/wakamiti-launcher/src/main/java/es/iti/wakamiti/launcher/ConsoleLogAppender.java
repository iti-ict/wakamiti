/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.launcher;


import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.filter.ThresholdFilter;
import org.apache.logging.log4j.core.layout.PatternLayout;

import java.util.concurrent.atomic.AtomicReference;


/**
 * Console appender used when the detailed console output is not requested ({@code --debug}). It only shows warnings
 * and errors, as a message without stack trace (the traces are still written to the log files), and prints them
 * through the progress renderer, if there is one running, so they do not get mixed with the progress line.
 */
final class ConsoleLogAppender extends AbstractAppender {

    static final String APPENDER_NAME = "LauncherConsoleAppender";

    private static final AtomicReference<LauncherProgressRenderer> PROGRESS = new AtomicReference<>();

    private ConsoleLogAppender() {
        super(
                APPENDER_NAME,
                ThresholdFilter.createFilter(Level.WARN, Filter.Result.ACCEPT, Filter.Result.DENY),
                PatternLayout.newBuilder().withPattern("%m").withAlwaysWriteExceptions(false).build(),
                true,
                null
        );
    }

    static void install(
            LoggerContext context
    ) {
        Configuration configuration = context.getConfiguration();
        ConsoleLogAppender appender = new ConsoleLogAppender();
        appender.start();
        configuration.addAppender(appender);
        configuration.getRootLogger().addAppender(appender, null, null);
        context.updateLoggers();
    }

    /**
     * Sets the renderer through which the messages are printed while it is showing the progress.
     *
     * @param renderer the active renderer, or {@code null} when there is none
     */
    static void attach(
            LauncherProgressRenderer renderer
    ) {
        PROGRESS.set(renderer);
    }

    @Override
    public void append(
            LogEvent event
    ) {
        String message = getLayout().toSerializable(event).toString();
        LauncherProgressRenderer renderer = PROGRESS.get();
        if (renderer != null) {
            renderer.printAbove(message);
        } else {
            System.out.println(message);
            System.out.flush();
        }
    }

}
