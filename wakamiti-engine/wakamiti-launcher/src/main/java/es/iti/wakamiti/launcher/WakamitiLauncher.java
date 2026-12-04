/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.launcher;


import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import org.apache.commons.cli.ParseException;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configurator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import es.iti.wakamiti.api.imconfig.Configuration;
import es.iti.wakamiti.api.util.WakamitiLogger;


/**
 * Main class for the WakamitiLauncher application.
 *
 * <p>This class contains the main method for launching Wakamiti. It parses command-line arguments,
 * initializes the logger, fetches and updates classpath, and runs the WakamitiRunner.</p>
 */
public final class WakamitiLauncher {

    private static final String CONSOLE_LEVEL_PROPERTY = "wakamiti.launcher.console.level";

    private WakamitiLauncher() {
    }

    private static Logger logger;
    private static boolean debugMode;

    /**
     * Retrieves the logger instance.
     *
     * @return The logger instance.
     */
    static Logger logger() {
        return logger;
    }

    /**
     * Whether detailed console output is enabled, either through {@code --debug} or {@code wakamiti.debug}.
     *
     * @return {@code true} if debug mode is active.
     */
    static boolean debugMode() {
        return debugMode;
    }

    /**
     * The main entry point for the WakamitiLauncher application.
     *
     * @param args The command-line arguments.
     */
    public static void main(
            final String[] args
    ) {
        CliArguments arguments = new CliArguments();
        try {
            arguments.parse(args);
            if (arguments.isHelpActive()) {
                arguments.printUsage();
                return;
            }
        } catch (ParseException e) {
            arguments.printUsage();
            System.exit(1);
        }

        Configuration wakamitiConfiguration;
        try {
            wakamitiConfiguration = arguments.wakamitiConfiguration();
        } catch (URISyntaxException e) {
            System.err.println(e.getMessage());
            System.exit(2);
            return;
        }
        debugMode = arguments.isDebugActive()
                || wakamitiConfiguration.get("debug", Boolean.class).orElse(false);
        logger = createLogger(wakamitiConfiguration.inner("log"), debugMode);
        if (logger.isDebugEnabled()) {
            logger.debug("{}", arguments);
        }

        try {
            new WakamitiLauncherFetcher(arguments).fetchAndUpdateClasspath();
            WakamitiRunner runner = new WakamitiRunner(arguments);

            if (arguments.isShowContributionsEnabled()) {
                // printed directly: an explicit request that must be visible even without debug mode
                System.out.println("The available contributions are the following:");
                System.out.println("------------------------------------");
                System.out.println(runner.getContributions());
                System.out.println("------------------------------------");
            }

            boolean passed = runner.run();
            if (!passed) {
                System.exit(3);
            }
        } catch (Exception e) {
            logger.error("Error: {}", e.toString());
            if (logger.isDebugEnabled()) {
                logger.error("<exception stack trace>", e);
            }
            System.exit(2);
        }
    }

    private static Logger createLogger(
            Configuration conf,
            boolean debug
    ) {
        String loggerName = "es.iti.wakamiti";
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        // Read by the console ThresholdFilter in log4j2*.xml, so it must be set before reconfiguring. Without debug mode
        // that console appender is off: warnings and errors are shown by ConsoleLogAppender, aware of the progress
        // line; log files are not affected.
        System.setProperty(CONSOLE_LEVEL_PROPERTY, debug ? "ALL" : "OFF");
        Level level = conf.get("level", String.class)
                .map(String::toUpperCase)
                .map(Level::toLevel)
                .orElse(Level.INFO);
        Optional<String> path = conf.get("path", String.class);
        boolean perScenario = conf.get("perScenario", Boolean.class).orElse(false);

        if (path.isPresent()) {
            String executionTimestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            if (perScenario) {
                System.setProperty(ScenarioLogAppender.LOG_PATH_PROPERTY, path.get());
                System.setProperty(ScenarioLogAppender.EXECUTION_TIMESTAMP_PROPERTY, executionTimestamp);
                Configurator.reconfigure(URI.create("log4j2.xml"));
                ScenarioLogAppender.install(context, loggerName);
            } else {
                String filename = path.get() + "/wakamiti-" + executionTimestamp + ".log";
                System.setProperty("path", filename);
                Configurator.reconfigure(URI.create("log4j2_file.xml"));
            }
        } else {
            Configurator.reconfigure(URI.create("log4j2.xml"));
        }
        if (!debug) {
            ConsoleLogAppender.install(context);
        }
        Configurator.setLevel(loggerName, level);          //NOSONAR
        if (debug) {
            Configurator.setLevel("es.iti.commons", level);    //NOSONAR
        }

        conf.inner("loggers").asProperties()
                .forEach((k, v) -> Configurator.setLevel(k.toString(), Level.toLevel(v.toString())));

        return WakamitiLogger.of(LoggerFactory.getLogger(loggerName));
    }

}
