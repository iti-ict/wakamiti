# CHANGELOG

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog][1],
and this project adheres to [Semantic Versioning][2].


## [2.1.0] - 2026-12-22

### Added
- Split the coverage report into modules with `jacoco.report.modules`, each one with its own class and source
  directories, so the HTML, XML and CSV reports show a separate view per module.


## [2.0.2] - 2026-09-29

### Changed
- Replace the Boolean `jacoco.report.merge` option with `NONE`, `ALL` and `HOST` modes.
- Generate a separate aggregate `.exec`, XML, CSV and HTML report for each configured host when using `HOST`.
- Include in each `HOST` report only classes present in that host's JaCoCo execution data.


## [2.0.1] - 2026-09-26

### Changed
- Include only covered classes in per-scenario execution data and XML/CSV reports.
- Generate only aggregate execution data and reports when `jacoco.report.merge` is enabled.

### Fixed
- Resolve report source files from the root directories configured in `jacoco.report.sources`.


## [2.0.0] - 2026-09-24

### Added
- Support multiple JaCoCo agents through `jacoco.dump.hosts`, combining their execution data per scenario.
- Add `jacoco.report.merge` to generate aggregate `.exec`, XML, CSV and HTML reports while preserving individual
  reports.
- Allow multiple class and source directories in `jacoco.report.classes` and `jacoco.report.sources`.

### Changed
- Replace `jacoco.dump.host` and `jacoco.dump.port` with the required `jacoco.dump.hosts` list using `host:port`
  entries.
- Require configured dump and report output paths to be existing directories.


## [1.2.0] - 2026-09-10

### Added
- Generate coverage segments for executed feature lifecycle hooks.

### Changed
- Upgrade dependencies: `org.ow2.asm:asm`


## [1.1.0] - 2026-07-31

### Changed
- Require Java 17.
- Upgrade Wakamiti Engine, JaCoCo and ASM.
- Publish an automatic module name instead of an explicit JPMS descriptor.


## [1.0.0] - 2025-09-19 

Initial release.


[1]: <https://keepachangelog.com>
[2]: <https://semver.org>
