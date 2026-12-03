# Graph Report - wakamiti-engine  (2026-11-22)

## Corpus Check
- 252 files · ~131,144 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 114 file(s) not represented in the graph (top: .feature 57, .properties 23, (none) 14)
- WARNING: 114 of 366 files seen (31%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 2991 nodes · 9475 edges · 125 communities (55 shown, 70 thin omitted)
- Extraction: 90% EXTRACTED · 10% INFERRED · 0% AMBIGUOUS · INFERRED: 955 edges (avg confidence: 0.85)
- Token cost: 205,776 input · 0 output

## Community Hubs (Navigation)
- Gherkin Dialect & Token Matching
- Wakamiti Core API Bootstrap
- Assert Providers Imports
- Plan Serialization & Core Tests
- Launcher Steps & Scanner Imports
- PlanNode Logger & JUnit Runners
- Assert Data Types
- Date Type Tests
- LSP Gherkin Document Map
- PlanNode Runner Results
- LSP Document Assessor & Completion
- Engine Docs & Changelog
- Date Data Type & Token Parser
- Launcher CLI Configuration
- JUnit5 Lifecycle Hook Tests
- Gherkin Plan Builder
- Maven Mojo & Logger Tests
- Gherkin Formatter & Descriptors
- Gherkin Resource Type & Lifecycle IT
- JUnit Platform Test Descriptors
- Property Evaluators
- Gherkin Parser Exceptions & Utils
- Gherkin AST Nodes (DocString/Table)
- LSP Diagnostics Helpers
- JUnit4 Runner Descriptions
- Lifecycle Hooks Integration Test
- Maven Artifact Fetching
- Test Step Definitions A
- Plan Node Builder Rules
- Number & Duration Providers
- LSP Language Server
- Gherkin Step & Comment Nodes
- Maven Fetch Results
- LSP Text Document Service
- Gherkin Parser Rule Types
- Maven Plugin Test Config
- LSP Gherkin Workspace
- JUnit4 Profile Reporting Tests
- Maven Mojos (Verify/Report)
- Lifecycle Probe Steps
- Gherkin Line Spans
- Test Step Definitions B
- Test Step Definitions C
- Gherkin Redefinition Rules
- Test Plan Factory
- Rule-Based Plan Transformer
- LSP Text Document Model
- Duration Core Types
- Maven Fetcher Repositories
- JUnit5 Test Engine
- Launcher Progress Renderer
- JUnit5 Profile Selector
- Runnable Backend
- Scenario Log Appender
- Gherkin Examples & Tags
- JUnit4 Profile Selector
- Lifecycle Backend
- Gherkin Parser Token Types
- Gherkin Parser Tests
- JUnit5 Profile Annotation
- Gherkin AST Builder
- PlanRunner Error Handling
- Maven Transfer Listener
- LSP Future & Logging Utils
- Default Backend Factory
- PlanNode Target Runner
- LSP Completion Helper
- Runnable Step Creation
- LSP TCP Socket Server
- Wakamiti JUnit4 Runner
- Builder Rule Consumers
- LSP Symbol Collector
- LSP Launcher CLI
- Maven Repository Session
- Backend Arguments
- Maven Fetcher Config
- Distribution Config
- Gherkin Feature Node
- Plan Runner
- Maven Test Logger
- Step Hinter
- Token Formatter
- Completion Context Map
- Java Version Test Rule
- Step Backend Data
- LSP Workspace Service
- Unary String Assert
- Docker Test Config
- Mojo Result
- Plan Topology Diagram
- String Similarity
- Expression Matcher Tests
- Tag Expression Filter
- MPL 2.0 License
- Runtime Config Test
- Engine Module POMs
- Abstract Backend
- Binary String Assert
- Wakamiti Fetcher
- Fetcher Test Cleanup
- Non-Runnable Backend
- Unary Number Assert
- Launcher Test Config
- Completion Type Enum
- Lifecycle Test Config
- Undefined Step Exception
- Runner State Enum
- Maven Fetcher Properties
- Docker Entrypoint
- Engine Parent POM
- Virtual Step Node Type

## God Nodes (most connected - your core abstractions)
1. `Token` - 113 edges
2. `PlanNodeRunner` - 91 edges
3. `Wakamiti` - 73 edges
4. `Parser` - 67 edges
5. `GherkinDocumentAssessor` - 67 edges
6. `ParserContext` - 62 edges
7. `RuleType` - 48 edges
8. `Location` - 46 edges
9. `GherkinPlanBuilder` - 45 edges
10. `PlanNodeBuilderRules` - 44 edges

## Surprising Connections (you probably didn't know these)
- `WakamitiTestEngine (JUnit Platform TestEngine)` --semantically_similar_to--> `WakamitiJUnitRunner (JUnit 4)`  [INFERRED] [semantically similar]
  wakamiti-junit5/README.md → wakamiti-junit/README.md
- `Profile-based execution (junit5)` --semantically_similar_to--> `Profile-based execution (@Profile)`  [INFERRED] [semantically similar]
  wakamiti-junit5/README.md → wakamiti-junit/README.md
- `wakamiti/wakamiti Docker image` --conceptually_related_to--> `wakamiti-launcher (standalone CLI)`  [INFERRED]
  wakamiti-docker/README.md → wakamiti-launcher/README.md
- `es.iti.wakamiti:wakamiti-junit` --depends_on--> `es.iti.wakamiti:wakamiti-core`  [EXTRACTED]
  wakamiti-junit/pom.xml → wakamiti-core/pom.xml
- `es.iti.wakamiti:wakamiti-junit5` --depends_on--> `es.iti.wakamiti:wakamiti-core`  [EXTRACTED]
  wakamiti-junit5/pom.xml → wakamiti-core/pom.xml

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Wakamiti entry-point modules over wakamiti-core** — wakamiti_launcher_readme_wakamiti_launcher, wakamiti_junit_readme_wakamiti_junit_runner, wakamiti_junit5_readme_wakamiti_test_engine, wakamiti_maven_plugin_readme, wakamiti_core_readme_wakamiti_core [INFERRED 0.85]
- **Profile-based execution in JUnit modules** — wakamiti_junit_readme_profile_execution, wakamiti_junit5_readme_profile_execution, changelog_release_2_10_0 [INFERRED 0.85]

## Communities (125 total, 70 thin omitted)

### Community 0 - "Gherkin Dialect & Token Matching"
Cohesion: 0.08
Nodes (11): GherkinDialect, GherkinDialectProvider, Parser, Builder, ITokenMatcher, ITokenScanner, ParserContext, ResourceLoader (+3 more)

### Community 1 - "Wakamiti Core API Bootstrap"
Cohesion: 0.06
Nodes (7): DefaultWakamitiAPI, WakamitiRuntimeConfigurationTest, TestFailureStep, TestInvalidStep, TestNonRunnableBackend, TestStep, WakamitiConfigurable

### Community 4 - "Launcher Steps & Scanner Imports"
Cohesion: 0.08
Nodes (4): TokenScanner, WakamitiSteps, WakamitiLauncher, WakamitiSteps

### Community 7 - "Assert Data Types"
Cohesion: 0.08
Nodes (8): WakamitiAssertTypes, WakamitiAssertDataType, WakamitiDataTypeBase, LocaleHintProvider, LocaleRegexProvider, LocaleTypeParser, TestWakamitiAssertTypesEn, TestwakamitiAssertTypesEs

### Community 8 - "Date Type Tests"
Cohesion: 0.10
Nodes (7): TestWakamitiDateTypeEn, TestWakamitiDateTypeEs, TestWakamitiDateTypeISO, TestWakamitiNumberTypeEn, TestWakamitiNumberTypeEs, GlobalPropertyEvaluatorTest, StepPropertyEvaluatorTest

### Community 9 - "LSP Gherkin Document Map"
Cohesion: 0.08
Nodes (3): GherkinDocumentMap, TextRange, TextSegment

### Community 11 - "LSP Document Assessor & Completion"
Cohesion: 0.12
Nodes (4): GherkinDocumentAssessor, TestCompletion, TestDiagnostics, TestUpdateDocument

### Community 12 - "Engine Docs & Changelog"
Cohesion: 0.05
Nodes (46): Wakamiti Engine CHANGELOG, --dry-run no-execution mode, wakamiti.log.perScenario, Release 1.0.0 (initial), Release 2.10.0 (JUnit profiles), Release 2.12.0 (wakamiti-junit5 launcher), Release 2.13.0 (Java 17), Release 2.7.0 (ChatGPT feature generator, X11) (+38 more)

### Community 13 - "Date Data Type & Token Parser"
Cohesion: 0.10
Nodes (7): WakamitiDateDataType, TemporalProperties, TemporalProperties, TemporalProperties, TemporalProperties, TokenParser, TestTokenParser

### Community 14 - "Launcher CLI Configuration"
Cohesion: 0.11
Nodes (5): CliArguments, JarUtil, WakamitiLauncherFetcher, WakamitiRunner, TestWakamitiLauncher

### Community 15 - "JUnit5 Lifecycle Hook Tests"
Cohesion: 0.10
Nodes (6): WakamitiRunnerFeatureLifecycleHooksTest, ExecutionProbe, RecordingListener, WakamitiRunnerLifecycleHooksTest, HookAwareRunner, RecordingListener

### Community 17 - "Maven Mojo & Logger Tests"
Cohesion: 0.15
Nodes (5): PlanNodeLoggerTest, ProjectStub, WakamitiAbstractMojoTest, WakamitiReportMojoTest, WakamitiVerifyMojoTest

### Community 18 - "Gherkin Formatter & Descriptors"
Cohesion: 0.09
Nodes (14): GherkinFormatter, Type, COMMENT, DESCRIPTION, DOCUMENT_CONTENT, DOCUMENT_END, DOCUMENT_START, EMPTY (+6 more)

### Community 19 - "Gherkin Resource Type & Lifecycle IT"
Cohesion: 0.17
Nodes (11): GherkinResourceType, PropertyEvaluatorIT, TestWakamitiLifecycleRunner, TestWakamitiLifecycleRunnerMultipleOutput, TestWakamitiRunner, TestWakamitiRunnerMultipleOutput, PropertyEvaluatorIT, TestWakamitiLifecycleRunner (+3 more)

### Community 20 - "JUnit Platform Test Descriptors"
Cohesion: 0.10
Nodes (6): NodeExecution, PlanNodeJUnitRunner, WakamitiClassDescriptor, LifecycleAction, WakamitiNodeDescriptor, WakamitiTestSources

### Community 21 - "Property Evaluators"
Cohesion: 0.10
Nodes (4): WrongStepDefinitionException, GlobalPropertyEvaluator, StepPropertyEvaluator, LocaleLoader

### Community 22 - "Gherkin Parser Exceptions & Utils"
Cohesion: 0.10
Nodes (9): GherkinLanguageConstants, StringUtils, ToString, Location, ParserException, AstBuilderException, CompositeParserException, NoSuchLanguageException (+1 more)

### Community 23 - "Gherkin AST Nodes (DocString/Table)"
Cohesion: 0.08
Nodes (5): Background, DataTable, DocString, TableCell, TableRow

### Community 25 - "JUnit4 Runner Descriptions"
Cohesion: 0.12
Nodes (4): PlanNodeStepJUnitRunner, PlanNodeJUnitRunner, PlanNodeStepJUnitRunner, WakamitiPlanNodeRunner

### Community 29 - "Maven Artifact Fetching"
Cohesion: 0.09
Nodes (3): MavenArtifactFetcher, ExclusionComparator, MavenFetchException

### Community 32 - "Number & Duration Providers"
Cohesion: 0.13
Nodes (4): BinaryNumberAssertProvider, DurationProvider, TypeParser, WakamitiNumberDataType

### Community 34 - "Gherkin Step & Comment Nodes"
Cohesion: 0.11
Nodes (6): Comment, CommentedNode, Node, ScenarioDefinition, Step, Snippets

### Community 35 - "Maven Fetch Results"
Cohesion: 0.11
Nodes (3): FetchedArtifact, MavenFetchResultImpl, MavenFetchResult

### Community 37 - "Gherkin Parser Rule Types"
Cohesion: 0.06
Nodes (32): RuleType, Background, _BackgroundLine, _Comment, DataTable, Description_Helper, DocString, _DocStringSeparator (+24 more)

### Community 38 - "Maven Plugin Test Config"
Cohesion: 0.06
Nodes (32): styles, output, treatStepsAsTests, ansi, showElapsedTime, showLogo, showStepSource, definitionTag (+24 more)

### Community 39 - "LSP Gherkin Workspace"
Cohesion: 0.12
Nodes (4): DocumentDiagnostics, DocumentSegment, GherkinWorkspace, TextFormatterTest

### Community 40 - "JUnit4 Profile Reporting Tests"
Cohesion: 0.09
Nodes (7): Description, WakamitiRunnerLifecycleHooksTest, HookAwareRunner, RecordingListener, WakamitiRunnerProfileReportingTest, ProfileBRunner, RecordingListener

### Community 41 - "Maven Mojos (Verify/Report)"
Cohesion: 0.12
Nodes (3): FailedControlMojo, WakamitiReporterMojo, WakamitiVerifyMojo

### Community 42 - "Lifecycle Probe Steps"
Cohesion: 0.11
Nodes (8): LifecycleProbeSteps, FailurePoint, FEATURE_SET_UP, FEATURE_TEAR_DOWN, PLAN_SET_UP, PLAN_TEAR_DOWN, SCENARIO_SET_UP, SCENARIO_TEAR_DOWN

### Community 43 - "Gherkin Line Spans"
Cohesion: 0.10
Nodes (4): GherkinLine, TableCellParser, GherkinLineSpan, SymbolCounter

### Community 48 - "Rule-Based Plan Transformer"
Cohesion: 0.09
Nodes (3): GherkinRedefinitionPlanTransformer, PlanNodeBuilderRule, RuleBasedPlanTransformer

### Community 50 - "Duration Core Types"
Cohesion: 0.14
Nodes (4): WakamitiDurationType, WakamitiCoreTypes, TestWakamitiDurationTypeEn, TestWakamitiDurationTypeEs

### Community 54 - "JUnit5 Profile Selector"
Cohesion: 0.16
Nodes (4): ProfileSelector, ProfileSelectorTest, WithoutProfile, WakamitiRunnerProfileReportingTest

### Community 57 - "Gherkin Examples & Tags"
Cohesion: 0.13
Nodes (4): Examples, Scenario, Tag, TaggedNode

### Community 58 - "JUnit4 Profile Selector"
Cohesion: 0.16
Nodes (6): ProfileSelector, ProfileSelectorTest, ProfileA, ProfileB, ProfileC, WithoutProfile

### Community 60 - "Lifecycle Backend"
Cohesion: 0.22
Nodes (3): LifecycleBackend, LifecycleBackendTest, TestStepContributor

### Community 61 - "Gherkin Parser Token Types"
Cohesion: 0.11
Nodes (16): TokenType, BackgroundLine, Comment, DocStringSeparator, Empty, EOF, ExamplesLine, FeatureLine (+8 more)

### Community 63 - "JUnit5 Profile Annotation"
Cohesion: 0.21
Nodes (10): Profile, WakamitiPlan, ProfileBRunner, ProfileA, ProfileB, ProfileC, WakamitiRuntimeConfigurationTest, TestExecutionListener (+2 more)

### Community 65 - "PlanRunner Error Handling"
Cohesion: 0.20
Nodes (3): PlanRunnerErrorHandlingTest, StubPlanRunner, TestablePlanNodeRunner

### Community 67 - "LSP Future & Logging Utils"
Cohesion: 0.16
Nodes (3): FutureUtil, ThrowableRunnable, LoggerUtil

### Community 71 - "Runnable Step Creation"
Cohesion: 0.24
Nodes (3): Argument, RunnableStep, RunnableStepResolver

### Community 73 - "Wakamiti JUnit4 Runner"
Cohesion: 0.21
Nodes (4): WakamitiJUnitRunner, LifecycleAction, Statement, Statement

### Community 74 - "Builder Rule Consumers"
Cohesion: 0.18
Nodes (5): PlanNodeBuilderRuleBiConsumer, PlanNodeBuilderRuleConsumer, RuleMethod, ALL, FIRST

### Community 80 - "Distribution Config"
Cohesion: 0.14
Nodes (13): executableBy, writableBy, applicationName, distributions, environmentVariables, fileSet, os, PATH (+5 more)

### Community 81 - "Gherkin Feature Node"
Cohesion: 0.28
Nodes (3): Feature, GherkinDocument, DocumentAdditionalInfo

### Community 86 - "Completion Context Map"
Cohesion: 0.29
Nodes (6): CompletionContextMap, CompletionContext, Section, COMMENT, MAIN, STEP

### Community 91 - "Docker Test Config"
Cohesion: 0.20
Nodes (9): output, title, path, wakamiti, htmlReport, log, nonRegisteredStepProviders, outputFilePath (+1 more)

### Community 93 - "Plan Topology Diagram"
Cohesion: 0.28
Nodes (9): Aggregator node type, Background, Feature, Scenario, Step, Step Aggregator node type, Step node type, Test Case node type (+1 more)

### Community 101 - "MPL 2.0 License"
Cohesion: 0.29
Nodes (5): wakamiti-engine/LICENSE.md, Mozilla Public License 2.0, MPL 2.0 file-level copyleft: modified source files must stay under MPL, MPL 2.0 larger work: may combine under other terms, MPL 2.0 patent grant and termination on patent litigation

### Community 102 - "Runtime Config Test"
Cohesion: 0.29
Nodes (3): WakamitiRuntimeConfigurationTest, RunListener, SecondPlan

### Community 103 - "Engine Module POMs"
Cohesion: 0.38
Nodes (7): es.iti.wakamiti:wakamiti-core, es.iti.wakamiti:wakamiti-docker, es.iti.wakamiti:wakamiti-junit, es.iti.wakamiti:wakamiti-junit5, es.iti.wakamiti:wakamiti-launcher, es.iti.wakamiti:wakamiti-lsp, es.iti.wakamiti:wakamiti-maven-plugin

### Community 112 - "Launcher Test Config"
Cohesion: 0.40
Nodes (4): wakamiti, debug, dryRun, something

### Community 113 - "Completion Type Enum"
Cohesion: 0.40
Nodes (4): CompletionType, KEYWORD, PROPERTY, STEP

### Community 114 - "Lifecycle Test Config"
Cohesion: 0.40
Nodes (4): wakamiti, outputFilePath, resourcePath, resourceTypes

### Community 116 - "Runner State Enum"
Cohesion: 0.50
Nodes (4): State, FINISHED, PREPARED, RUNNING

## Knowledge Gaps
- **94 isolated node(s):** `es.iti.wakamiti:wakamiti-engine`, `None`, `EOF`, `Empty`, `Comment` (+89 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 485 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **70 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `GherkinDocumentAssessor` connect `LSP Document Assessor & Completion` to `Wakamiti Core API Bootstrap`, `Gherkin Step & Comment Nodes`, `Plan Serialization & Core Tests`, `Launcher Steps & Scanner Imports`, `LSP Completion Helper`, `LSP Gherkin Workspace`, `LSP Gherkin Document Map`, `LSP Symbol Collector`, `Gherkin Feature Node`, `LSP Text Document Model`, `LSP Diagnostics Helpers`, `Gherkin Examples & Tags`, `LSP Code Actions & Diagnostics`, `Gherkin Parser Tests`?**
  _High betweenness centrality (0.048) - this node is a cross-community bridge._
- **What connects `es.iti.wakamiti:wakamiti-engine`, `None`, `EOF` to the rest of the system?**
  _94 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Gherkin Dialect & Token Matching` be split into smaller, more focused modules?**
  _Cohesion score 0.08323620823620824 - nodes in this community are weakly interconnected._
- **Why does `Parser` connect `Gherkin Dialect & Token Matching` to `Gherkin Parser Token Types`, `Launcher Steps & Scanner Imports`, `Gherkin Parser Rule Types`, `Gherkin Parser Tests`?**
  _High betweenness centrality (0.041) - this node is a cross-community bridge._
- **Should `Wakamiti Core API Bootstrap` be split into smaller, more focused modules?**
  _Cohesion score 0.06298904538341157 - nodes in this community are weakly interconnected._
- **Why does `Token` connect `Gherkin Dialect & Token Matching` to `Gherkin AST Builder`, `Launcher Steps & Scanner Imports`, `Gherkin Line Spans`, `Token Formatter`, `Gherkin Parser Exceptions & Utils`, `Gherkin Parser Token Types`, `AST Builder Stack`?**
  _High betweenness centrality (0.039) - this node is a cross-community bridge._
- **Should `Assert Providers Imports` be split into smaller, more focused modules?**
  _Cohesion score 0.06734867860187553 - nodes in this community are weakly interconnected._