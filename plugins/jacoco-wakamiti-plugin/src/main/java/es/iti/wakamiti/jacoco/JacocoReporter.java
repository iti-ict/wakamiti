/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.jacoco;


import static es.iti.wakamiti.api.util.StringUtils.format;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

import org.jacoco.core.analysis.Analyzer;
import org.jacoco.core.analysis.CoverageBuilder;
import org.jacoco.core.analysis.IBundleCoverage;
import org.jacoco.core.analysis.IClassCoverage;
import org.jacoco.core.data.ExecutionData;
import org.jacoco.core.data.ExecutionDataStore;
import org.jacoco.core.tools.ExecDumpClient;
import org.jacoco.core.tools.ExecFileLoader;
import org.jacoco.report.DirectorySourceFileLocator;
import org.jacoco.report.FileMultiReportOutput;
import org.jacoco.report.IReportGroupVisitor;
import org.jacoco.report.IReportVisitor;
import org.jacoco.report.ISourceFileLocator;
import org.jacoco.report.MultiReportVisitor;
import org.jacoco.report.MultiSourceFileLocator;
import org.jacoco.report.csv.CSVFormatter;
import org.jacoco.report.html.HTMLFormatter;
import org.jacoco.report.xml.XMLFormatter;
import org.slf4j.Logger;

import es.iti.commons.jext.Extension;
import es.iti.wakamiti.api.WakamitiException;
import es.iti.wakamiti.api.event.Event;
import es.iti.wakamiti.api.extensions.EventObserver;
import es.iti.wakamiti.api.plan.NodeType;
import es.iti.wakamiti.api.plan.PlanNodeSnapshot;
import es.iti.wakamiti.api.plan.Result;
import es.iti.wakamiti.api.util.WakamitiLogger;


/**
 * Reports Jacoco execution information.
 */
@Extension(
        provider = "es.iti.wakamiti",
        name = "jacoco-reporter",
        version = "3.1",
        priority = Extension.NORMAL_PRIORITY + 1
)
public class JacocoReporter implements EventObserver {

    private static final Logger LOGGER = WakamitiLogger.forClass(JacocoReporter.class);

    private List<String> hosts;
    private int retries;
    private Path output;
    private Path xml;
    private Path csv;
    private Path html;
    private List<Path> classes;
    private List<Path> sources;
    private Map<String, JacocoModule> modules = Map.of();
    private int tabwidth;
    private String name;
    private JacocoMergeMode mergeMode = JacocoMergeMode.NONE;

    private ExecFileLoader fileLoader;
    private ExecDumpClient dumpClient;
    private final Set<String> initializedAggregates = new LinkedHashSet<>();
    private final Set<String> initializedSegments = new LinkedHashSet<>();
    private final Set<File> executionFiles = new LinkedHashSet<>();

    /**
     * @param hosts host and port endpoints of the JaCoCo TCP dump agents
     */
    public void setHosts(
            List<String> hosts
    ) {
        this.hosts = hosts;
    }

    /**
     * @param retries connection retries allowed when dumping execution data
     */
    public void setRetries(
            int retries
    ) {
        this.retries = retries;
    }

    /**
     * @param output base path for generated {@code .exec} files
     */
    public void setOutput(
            Path output
    ) {
        this.output = output;
    }

    /**
     * @param xml base path for generated XML reports
     */
    public void setXml(
            Path xml
    ) {
        this.xml = xml;
    }

    /**
     * @param csv base path for generated CSV reports
     */
    public void setCsv(
            Path csv
    ) {
        this.csv = csv;
    }

    /**
     * Sets the path used to produce the final aggregate HTML report.
     *
     * @param html directory receiving the aggregate HTML report
     */
    public void setHtml(
            Path html
    ) {
        this.html = html;
    }

    /**
     * @param classes root directories searched recursively for analyzed {@code .class} files
     */
    public void setClasses(
            List<Path> classes
    ) {
        this.classes = classes;
    }

    /**
     * @param sources root directory searched for Java sources linked in reports
     */
    public void setSources(
            List<Path> sources
    ) {
        this.sources = sources;
    }

    /**
     * Sets the report modules. When not empty, the report shows one view per module
     * instead of a single bundle built from {@code classes} and {@code sources}.
     *
     * @param modules modules by name, in the order they must appear in the report
     */
    public void setModules(
            Map<String, JacocoModule> modules
    ) {
        this.modules = modules;
    }

    /**
     * @param tabwidth tab width used to calculate source-report columns
     */
    public void setTabwidth(
            int tabwidth
    ) {
        this.tabwidth = tabwidth;
    }

    /**
     * @param name display name assigned to generated JaCoCo bundles
     */
    public void setName(
            String name
    ) {
        this.name = name;
    }

    /**
     * @param mergeMode scope used to aggregate execution data and reports
     */
    void setMergeMode(
            JacocoMergeMode mergeMode
    ) {
        this.mergeMode = mergeMode;
    }

    @Override
    public void eventReceived(
            Event event
    ) {
        if (event.data() != null) {
            PlanNodeSnapshot snapshot = (PlanNodeSnapshot) event.data();
            if (snapshot.getNodeType() == NodeType.TEST_CASE) {
                String segmentId = snapshot.getId();
                dump(segmentId, mergeMode == JacocoMergeMode.NONE);
                if (mergeMode == JacocoMergeMode.NONE && (xml != null || csv != null)) {
                    executeSingle(segmentId);
                }
            } else if (mergeMode != JacocoMergeMode.NONE && isExecutedLifecycleHook(snapshot)) {
                dump(snapshot.getId(), false);
            }
        }

        if (Event.AFTER_WRITE_OUTPUT_FILES.equals(event.type())) {
            executeFinal();
        }
    }

    private boolean isExecutedLifecycleHook(
            PlanNodeSnapshot snapshot
    ) {
        return snapshot.getNodeType() == NodeType.LIFECYCLE_HOOK
                && snapshot.getResult() != null
                && snapshot.getResult() != Result.SKIPPED;
    }

    @Override
    public boolean acceptType(
            String eventType
    ) {
        return List.of(Event.NODE_RUN_FINISHED, Event.AFTER_WRITE_OUTPUT_FILES).contains(eventType);
    }

    private ExecDumpClient dumpClient() {
        if (dumpClient == null) {
            dumpClient = new ExecDumpClient() {

                @Override
                protected void onConnecting(
                        final InetAddress address,
                        final int port
                ) {
                    LOGGER.debug("Connecting to {}:{}...", address, port);
                }

                @Override
                protected void onConnectionFailure(
                        final IOException exception
                ) {
                    LOGGER.warn(exception.getMessage());
                }
            };
        }
        return dumpClient;
    }

    private ExecFileLoader fileLoader() {
        return fileLoader == null ? new ExecFileLoader() : fileLoader;
    }

    private void dump(
            String id,
            boolean saveSegment
    ) {
        try {
            ensureDirectory(output);
        } catch (IOException e) {
            throw new WakamitiException("Cannot create jacoco execution-data directory '{}'", output, e);
        }

        final ExecDumpClient client = dumpClient();
        client.setReset(true);
        client.setRetryCount(retries);

        File segment = saveSegment ? output.resolve(format("{}.exec", id)).toFile() : null;
        List<IOException> failures = new ArrayList<>();
        for (String endpoint : hosts) {
            String[] parts = endpoint.split(":", 2);
            try {
                final ExecFileLoader loader = client.dump(parts[0], Integer.parseInt(parts[1]));
                if (saveSegment) {
                    LOGGER.debug("Writing execution data from {} to {}", endpoint, segment);
                    coveredExecutionData(loader).save(segment, initializedSegments.contains(id));
                    initializedSegments.add(id);
                    executionFiles.add(segment);
                } else {
                    String aggregateKey = aggregateKey(parts[0]);
                    File aggregate = aggregateFile(output, ".exec", parts[0]);
                    LOGGER.debug("Writing aggregate execution data from {} to {}", endpoint, aggregate);
                    loader.save(aggregate, initializedAggregates.contains(aggregateKey));
                    initializedAggregates.add(aggregateKey);
                }
            } catch (IOException e) {
                failures.add(new IOException(format("Cannot dump execution data from '{}'", endpoint), e));
            }
        }

        if (!failures.isEmpty()) {
            WakamitiException exception = new WakamitiException(
                    format("Cannot dump jacoco coverage data for '{}' from {} endpoint(s)", id, failures.size()),
                    failures.get(0)
            );
            failures.stream().skip(1).forEach(exception::addSuppressed);
            throw exception;
        }
    }

    private List<File> searchFiles(
            Path root,
            String extension
    ) {
        final List<File> foundFiles = new ArrayList<>();
        try (Stream<Path> walkStream = Files.walk(root)) {
            walkStream.filter(p -> p.toFile().isFile())
                    .filter(p -> p.getFileName().toString().endsWith(extension))
                    .forEach(f -> foundFiles.add(f.toFile()));
        } catch (IOException e) {
            throw new WakamitiException("Cannot search file with extension '{}'", extension, e);
        }
        return foundFiles;
    }

    private ISourceFileLocator getSourceLocator() {
        return getSourceLocator(sources);
    }

    private ISourceFileLocator getSourceLocator(
            List<Path> sourceRoots
    ) {
        final MultiSourceFileLocator multi = new MultiSourceFileLocator(tabwidth);
        for (Path root : sourceRoots) {
            multi.add(new DirectorySourceFileLocator(root.toFile(), null, tabwidth));
        }
        return multi;
    }

    private IBundleCoverage analyze(
            String name,
            final ExecutionDataStore data,
            boolean coveredOnly,
            boolean executionDataOnly
    ) throws IOException {
        return analyze(name, classes, data, coveredOnly, executionDataOnly);
    }

    private IBundleCoverage analyze(
            String name,
            List<Path> classRoots,
            final ExecutionDataStore data,
            boolean coveredOnly,
            boolean executionDataOnly
    ) throws IOException {
        final CoverageBuilder builder = new CoverageBuilder();
        final List<IClassCoverage> noMatchClasses = new ArrayList<>();
        final Analyzer analyzer = new Analyzer(data, coverage -> {
            if (coverage.isNoMatch()) {
                noMatchClasses.add(coverage);
            }
            if ((!coveredOnly || coverage.getInstructionCounter().getCoveredCount() > 0)
                    && (!executionDataOnly || data.get(coverage.getId()) != null)) {
                builder.visitCoverage(coverage);
            }
        });
        for (Path root : classRoots) {
            for (final File f : searchFiles(root, ".class")) {
                analyzer.analyzeAll(f);
            }
        }
        printNoMatchWarning(noMatchClasses);
        return builder.getBundle(name);
    }

    private ExecFileLoader coveredExecutionData(
            ExecFileLoader source
    ) {
        final ExecFileLoader filtered = new ExecFileLoader();
        source.getSessionInfoStore().accept(filtered.getSessionInfoStore());
        source.getExecutionDataStore().getContents().stream()
                .filter(ExecutionData::hasHits)
                .forEach(filtered.getExecutionDataStore()::put);
        return filtered;
    }

    private void printNoMatchWarning(
            final Collection<IClassCoverage> nomatch
    ) {
        if (!nomatch.isEmpty()) {
            LOGGER.warn("Some classes do not match with execution data.");
            LOGGER.warn("For report generation the same class files must be used as at runtime.");
            for (final IClassCoverage c : nomatch) {
                LOGGER.warn("Execution data for class '{}' does not match.", c.getName());
            }
        }
    }

    private void executeFinal() {
        if (mergeMode == JacocoMergeMode.NONE) {
            executeFinalHtmlReport();
            return;
        }

        if (mergeMode == JacocoMergeMode.ALL) {
            executeAggregateReport(null);
        } else {
            for (String endpoint : hosts) {
                executeAggregateReport(endpoint.split(":", 2)[0]);
            }
        }
    }

    private void executeSingle(
            String id
    ) {
        File executionFile = output.resolve(format("{}.exec", id)).toFile();
        if (!executionFile.exists()) {
            LOGGER.warn("No execution data file provided for coverage segment '{}'", id);
            return;
        }
        executeReport(
                List.of(executionFile),
                format("{} - {}", name, id),
                xml == null ? null : xml.resolve(format("{}.xml", id)),
                csv == null ? null : csv.resolve(format("{}.csv", id)),
                null,
                true,
                false
        );
    }

    private void executeFinalHtmlReport() {
        if (html == null || executionFiles.isEmpty()) {
            return;
        }
        executeReport(executionFiles, name, null, null, html, false, false);
    }

    private void executeAggregateReport(
            String host
    ) {
        File executionFile = aggregateFile(output, ".exec", host);
        if (!executionFile.exists()) {
            LOGGER.warn("No execution data file provided for aggregate coverage report{}",
                    host == null ? "" : format(" for host '{}'", host));
            return;
        }
        executeReport(
                List.of(executionFile),
                host == null ? name : format("{} - {}", name, host),
                xml == null ? null : aggregatePath(xml, ".xml", host),
                csv == null ? null : aggregatePath(csv, ".csv", host),
                html == null ? null : aggregatePath(html, "", host),
                false,
                mergeMode == JacocoMergeMode.HOST
        );
    }

    private void executeReport(
            Collection<File> files,
            String bundleName,
            Path xmlOutput,
            Path csvOutput,
            Path htmlOutput,
            boolean coveredOnly,
            boolean executionDataOnly
    ) {
        final ExecFileLoader loader = fileLoader();
        try {
            for (File file : files) {
                if (file.exists()) {
                    LOGGER.info("Loading execution data file {}", file.getAbsolutePath());
                    loader.load(file);
                }
            }
            final ExecutionDataStore data = loader.getExecutionDataStore();
            final IReportVisitor visitor = createReportVisitor(xmlOutput, csvOutput, htmlOutput);
            visitor.visitInfo(loader.getSessionInfoStore().getInfos(), data.getContents());
            if (modules == null || modules.isEmpty()) {
                IBundleCoverage bundle = analyze(bundleName, data, coveredOnly, executionDataOnly);
                LOGGER.info("Analyzing {} classes.", bundle.getClassCounter().getTotalCount());
                visitor.visitBundle(bundle, getSourceLocator());
            } else {
                visitModules(visitor.visitGroup(bundleName), data, coveredOnly, executionDataOnly);
            }
            visitor.visitEnd();
        } catch (IOException e) {
            throw new WakamitiException("Cannot generate jacoco coverage report '{}'", bundleName, e);
        }
    }

    private void visitModules(
            IReportGroupVisitor group,
            ExecutionDataStore data,
            boolean coveredOnly,
            boolean executionDataOnly
    ) throws IOException {
        List<Map.Entry<String, JacocoModule>> entries = new ArrayList<>(modules.entrySet());
        int threads = Math.max(1, Math.min(entries.size(), Runtime.getRuntime().availableProcessors()));
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            // The modules are analyzed concurrently, but visited in the configured order, since the
            // report visitors are not thread-safe.
            List<Future<IBundleCoverage>> analyses = new ArrayList<>();
            for (Map.Entry<String, JacocoModule> module : entries) {
                analyses.add(executor.submit(() -> analyze(
                        module.getKey(), module.getValue().classes(), data, coveredOnly, executionDataOnly
                )));
            }
            for (int i = 0; i < entries.size(); i++) {
                visitModule(group, entries.get(i), result(analyses.get(i)));
            }
        } finally {
            executor.shutdownNow();
        }
    }

    private void visitModule(
            IReportGroupVisitor group,
            Map.Entry<String, JacocoModule> module,
            IBundleCoverage bundle
    ) throws IOException {
        int classCount = bundle.getClassCounter().getTotalCount();
        if (classCount == 0) {
            LOGGER.debug("Module '{}' has no classes to report.", module.getKey());
            return;
        }
        LOGGER.info("Analyzing {} classes of module '{}'.", classCount, module.getKey());
        group.visitBundle(bundle, getSourceLocator(module.getValue().sources()));
    }

    private IBundleCoverage result(
            Future<IBundleCoverage> analysis
    ) throws IOException {
        try {
            return analysis.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while analyzing the report modules", e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof IOException) {
                throw (IOException) e.getCause();
            }
            throw new WakamitiException("Cannot analyze the report modules", e.getCause());
        }
    }

    private IReportVisitor createReportVisitor(
            Path xmlOutput,
            Path csvOutput,
            Path htmlOutput
    ) throws IOException {
        final List<IReportVisitor> visitors = new ArrayList<>();
        if (xmlOutput != null) {
            ensureParentDirectory(xmlOutput);
            final XMLFormatter formatter = new XMLFormatter();
            visitors.add(formatter.createVisitor(new FileOutputStream(xmlOutput.toFile())));
        }
        if (csvOutput != null) {
            ensureParentDirectory(csvOutput);
            final CSVFormatter formatter = new CSVFormatter();
            visitors.add(formatter.createVisitor(new FileOutputStream(csvOutput.toFile())));
        }
        if (htmlOutput != null) {
            ensureDirectory(htmlOutput);
            visitors.add(new HTMLFormatter().createVisitor(new FileMultiReportOutput(htmlOutput.toFile())));
        }
        return new MultiReportVisitor(visitors);
    }

    private void ensureParentDirectory(
            Path path
    ) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            ensureDirectory(parent);
        }
    }

    private void ensureDirectory(
            Path directory
    ) throws IOException {
        Files.createDirectories(directory);
    }

    private File aggregateFile(
            Path base,
            String extension,
            String host
    ) {
        return aggregatePath(base, extension, host).toFile();
    }

    private Path aggregatePath(
            Path base,
            String extension,
            String host
    ) {
        String suffix = mergeMode == JacocoMergeMode.HOST ? "-" + host : "";
        return Path.of(base.toString() + suffix + extension);
    }

    private String aggregateKey(
            String host
    ) {
        return mergeMode == JacocoMergeMode.ALL ? JacocoMergeMode.ALL.name() : host;
    }

}
