# CHANGELOG

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).


## [2.13.0] - 2026-12-22

### Added
- A listener can now be registered in the event dispatcher to be notified right before and right after each observer
  handles an event, and each reporter generates its report, so a tool can tell what is running and for how long.

### Changed
- The duration of a plan node that contains other nodes (test case, feature, plan) is now its total elapsed time, from
  its own start to its own finish, instead of the sum of the durations of its children. It therefore includes the
  preparation and cleanup around its children and is no longer overcounted when children overlap.


## [2.12.0] - 2026-12-03

### Added
- Observers are now notified of every plan node that is skipped without being executed (for example, after an error
  when `stopExecutionOnError` is enabled), so tools following the execution can account for them as they happen.
- Execution results now have a human-readable name (e.g. "not implemented") for displaying them to users.
- Extensible HTTP token provider API with configurable retrieval strategies and optional shared token caching.
- `JwtProvider` and its configuration for credential-based JWT retrieval, configurable JSON fields and token path, and
  expiration-aware caching.

### Changed
- `Oauth2Provider` now uses the shared token-provider cache, isolating entries by endpoint, grant, client and configured
  parameters.
- Upgrade dependencies: `es.iti.wakamiti:wakamiti-starter`

### Fixed
- `ExecutableTreeNode.errors()` includes errors recorded on aggregate nodes as well as their descendants, with the
  aggregate's own error first.


## [2.11.0] - 2026-09-24

### Added
- `Backend#getContributor(...)` resolves step contributors owned by the current backend.

### Changed
- Deprecated `WakamitiContributors#getContributor(...)`; during execution it now delegates to the current backend while
  preserving the global lookup as a compatibility fallback outside an execution context.

### Fixed
- Prevent custom steps from updating a contributor owned by a different backend.


## [2.10.0] - 2026-09-10

### Added
- Support setup and tear-down operations at plan, feature and scenario levels.
- Support optional early termination of pending execution after internal Wakamiti `ERROR` results, controlled by
  `wakamiti.stopExecutionOnError`.
- Added `wakamiti.log.perScenario` configuration to declare whether launcher logging should split execution logs into
  one file per scenario.

### Fixed
- Serialize JSON report timestamps `snapshotInstant`, `startInstant`, and `finishInstant` as real UTC ISO-8601 instants.
- Preserve correct UTC instants when aggregating child snapshot timestamps and when normalizing legacy local timestamp 
  inputs.


## [2.9.0] - 2026-07-31

### Changed
- Require Java 17.
- Upgrade `wakamiti-starter`, Jackson, SnakeYAML, Apache Commons Configuration and the remaining managed dependencies.
- Use standard `ServiceLoader` provider instantiation for `ConfigurationFactory`.
- Align scalar and generic configuration conversion with Apache Commons Configuration.

### Fixed
- Preserve repeated string, boolean, numeric and date values when loading multi-valued properties from JSON, YAML, XML, properties, maps and annotations.
- Preserve duplicate scalar values while still preventing infinite recursion in cyclic configuration containers.
- Resolve `classpath:` configuration resources with the requested class loader and report missing resources clearly.


## [2.8.0] - 2026-06-16

### Added
- `ExecutionState` now stores the returned value of the execution as `response`.
- `PlanNodeSnapshot` now includes `response` so it is preserved in serialized plan snapshots.


## [2.7.0] - 2026-03-30

### Added
- `@AnnotatedConfiguration` now supports loading external configuration files via `path`.
- `@AnnotatedConfiguration` now supports importing a subsection from external files via `pathPrefix`.

### Fixed
- Core and contributor versions are now compared by numeric major/minor components.


## [2.6.0] - 2026-03-13

### Added
- Dry run mode.


## [2.5.2] - 2024-12-11

### Added
- Abstract HttpClient retry functionality.


## [2.5.1] - 2024-11-25

### Changed
- Json serialization ignores null values.
- Abstract HttpClient.


## [2.5.0] - 2024-09-09

### Added
- Utility interface `BiFunctionThrowable`.
- Path temporal placeholder for a specific instant.
- New methods in JsonUtils to convert to any type.
- Abstract HttpClient.
- StringUtils class.

### Changed
- Authentication utility classes are moved to the api library.
- Datatype AbstractProvider and ExpressionMatcher are moved to the api library.
- `immutable-config` library functionality is included.

### Fixed
- `ID([\w-]+)` is now the default value of `idTagPattern`.
- The map util accepts null values.
- Resource relative path.


## [2.4.1] - 2024-04-16

### Changed
- Upgrade dependencies: `wakamiti-plugin-starter`.


## [2.4.0] - 2024-03-22

### Added
- Version compatibility check when plugins are loaded.

### Changed
- Upgrade dependencies: `wakamiti-starter`

### Fixed
- Windows path issues.


## [2.3.3] - 2023-09-14

### Fixed
- Add dependency `junit:juni:4.13.2` to `dependencyManagement`.


## [2.3.2] - 2023-09-11

### Changed
- Pom flatten mode.


## [2.3.1] - 2023-09-08

### Changed
- Moved Bill of materials dependencies.


## [2.3.0] - 2023-09-08

### Changed
- Upgrade dependencies: `es.iti.commons:jext`, `org.apache.groovy`.

### Removed
- Unused dependencies: `xerces:xercesImpl`, `org.apache.poi:poi-ooxml`, `org.xmlunit:xmlunit-core`.

### Fixed
- JsonUtils and XmlUtils issues when return null values.


## [2.1.1] - 2023-07-07

### Fixed
- Property `workingDir`.


## [2.1.0] - 2023-07-05

### Added
- Extra properties in Backend context.
- Delete WakamitiVersion class.
- Add WakamitiLogger forName method.
- New property `workingDir`.


## [2.0.1] - 2023-06-22

### Fixed
- Output field `errorClassifier` was not included when `outputFilePerTestCase = true`.


## [2.0.0] - 2023-05-22

### Added
- Gpath expressions in json and xml evaluators.

### Modified
- Renamed packages to ```es.iti.wakamiti.*```.
- Default configuration file is now ```wakamiti.yaml```.


## [1.5.1] - 2023-04-20

### Added
- Include error classifiers in the result.


## [1.5.0] - 2023-01-17

### Added
- Property evaluators to read global properties and the results of previous steps [issue: #66].


## [1.4.0] - 2022-05-09

Initial release.  
