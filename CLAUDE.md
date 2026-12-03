# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Wakamiti is a BDD-style black-box testing framework: Gherkin test plans are executed by an engine whose
steps, data types, reporters, etc. come from pluggable modules. This repo is a multi-module Maven tree
containing the API, the engine and its launchers, the built-in plugins, the `jext` extension library,
a plugin archetype, examples, the VS Code extension and the docs site.

## Environment

- Java 17.
- Always use the Maven wrapper (`./mvnw`, or `mvnw.cmd` on Windows).

## Commands

```bash
# Full local build (installs all artifacts to ~/.m2)
./mvnw install -DskipTests -DskipExampleTests

# Build/test a single module (add -am to also build what it depends on)
./mvnw -pl wakamiti-engine/wakamiti-core test
./mvnw -pl plugins/rest-wakamiti-plugin test

# Single test class / method
./mvnw -pl wakamiti-engine/wakamiti-core test -Dtest=PlanNodeLoggerTest
./mvnw -pl wakamiti-engine/wakamiti-core test -Dtest=PlanNodeLoggerTest#methodName

# Package the standalone launcher ZIP (-> wakamiti-engine/wakamiti-launcher/target/wakamiti-bin-{version}.zip)
./mvnw -pl wakamiti-engine/wakamiti-launcher -am package -DskipTests
```

- Checkstyle runs in the `validate` phase with `failOnViolation=true` (rules in `wakamiti-checkstyle`,
  line length 160, test sources included, `module-info.java` excluded), so any build fails on style
  violations. A license header is enforced.
- The enforcer plugin checks dependency convergence (non-test scopes).
- The `examples/*` modules are only added to the root aggregator when `skipTests` is **not** set
  (`tests` profile in the root `pom.xml`).
- CI (`.github/workflows/validate_pr.yml`) runs `./mvnw install` + Sonar on JDK 17.
- Tests use JUnit 4 + AssertJ; surefire runs with the JaCoCo agent.
- Docs site (`wakamiti-doc`) is a separate Astro/pnpm project, not part of the Maven build.

## Versioning and changelogs

- The root `pom.xml` and `plugins/pom.xml` are pure aggregators (their own version is irrelevant).
- Each module is versioned independently (e.g. a plugin at `3.0.0-SNAPSHOT` while the starter is
  `1.4.0-SNAPSHOT`) and inherits from `wakamiti-starter` / `wakamiti-plugin-starter`, possibly pinned
  to a released version rather than the one in the tree. Check the module's pom before assuming a local
  change in `wakamiti-api` is visible to it.
- Each module has its own `CHANGELOG.md` in Keep a Changelog format; add entries under `[Unreleased]`
  when changing a module's behavior. Describe the change functionally, from the point of view of what a user or
  integrator can now do or observe; do not mention classes, methods, constants or other implementation details
  (a configuration property or CLI option the user sets is fine). Entries reflect the net change compared with what
  is already in the branch, not the intermediate steps of the development. Bumping a plugin's
  `@Extension(version = ...)` usually accompanies a module version bump.
- Commits follow Conventional Commits with a module scope: `feat(html-report): ...`,
  `fix(engine): ...`, `fix(api): ...`, `chore(core): ...`, `docs(plugins): ...`.

## Architecture

**Extension mechanism (`jext`).** Everything pluggable is a `jext` extension: a class annotated with
`@es.iti.commons.jext.Extension(provider, name, version, ...)` implementing an extension point. The
`ExtensionProcessor` annotation processor validates these at compile time and generates
`META-INF/services/<extension-point>` files; at runtime `ExtensionManager` loads them via
`ServiceLoader` (plus optional external `ExtensionLoader`s). Never hand-write service descriptors.

**Extension points (`wakamiti-api/.../api/extensions`)** — `StepContributor`, `ConfigContributor`,
`DataTypeContributor`, `PlanBuilder`, `PlanTransformer`, `ResourceType`, `LoaderContributor`,
`PropertyEvaluator`, `EventObserver`, `Reporter`. `WakamitiContributors` (API) is the registry that
resolves them through the `ExtensionManager`.

**Step definitions.** A `StepContributor` declares methods with `@Step(value = "<i18n.key>", args = ...)`.
The step's actual Gherkin text lives in a resource bundle referenced by `@I18nResource("<bundle>")`
on the class (e.g. `iti_wakamiti_wakamiti-rest.properties` and `_es` variants), with typed placeholders
like `{name:text}`, `{integer-assertion}`. Adding a step therefore means editing both the Java method
and every language's `.properties` file.

**Engine flow (`wakamiti-engine/wakamiti-core`).** `Wakamiti` is the singleton facade:
configuration → `createPlanFrom*` (a `PlanBuilder` for the resource type, e.g. Gherkin, builds a
`PlanNode` tree; `PlanTransformer`s adjust it) → `executePlan` (`runner/PlanRunner` →
`PlanNodeRunner`, with a `BackendFactory` matching each step to a contributor method) →
`writeOutputFile` (JSON result via `JsonPlanSerializer`) → `generateReports` (`Reporter` extensions
such as html-report, allure, cucumber-exporter read that output). Progress and lifecycle are published
as events through the `EventDispatcher` to `EventObserver`s. Lifecycle hooks (`@SetUp`/`@TearDown`,
Gherkin `@Before`/`@After`) record errors on aggregate nodes (plan/feature), not only on scenarios.

**Launchers** all drive the same `Wakamiti` facade:
- `wakamiti-junit` (JUnit 4 runner), `wakamiti-junit5` (Jupiter dynamic tests),
  `wakamiti-maven-plugin` (Maven lifecycle),
- `wakamiti-launcher`: standalone CLI that resolves `launcher.modules` Maven coordinates at runtime
  (`WakamitiFetcher`) and caches them; `--clean` forces re-resolution, `--debug` restores detailed
  per-step console output.
- `wakamiti-lsp` is the language server used by `wakamiti-vscode-extension`; `wakamiti-docker` builds
  the `wakamiti/wakamiti` image.

**Configuration** is a `wakamiti.yaml` under the `wakamiti:` prefix (`resourceTypes`, `launcher.modules`,
`outputFilePath`, plugin-specific sections like `htmlReport`), handled by the `imconfig` API.

## New plugins

Generate from the archetype (see `plugin-development-guide.md`): install
`wakamiti-plugin-maven-archetype`, run `archetype:generate` inside `plugins/`, then **register the
module in `plugins/pom.xml`** or it won't be built. Follow existing plugins' patterns for contributor
registration.
