# CHANGELOG

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog][1],
and this project adheres to [Semantic Versioning][2].


## [1.4.0] - 2026-12-03

### Added
- JWT authentication with configurable JSON login requests and token caching.

### Changed
- JMeter's execution summary is no longer printed to the console; it is only logged when the TRACE level is enabled.


## [1.3.0] - 2026-09-10

### Changed
- Upgrade dependencies: `us.abstracta.jmeter:jmeter-java-dsl`, `org.jetbrains.kotlin:kotlin-stdlib`,
  `org.jetbrains.kotlin:kotlin-stdlib-jdk8`, `com.helger.commons:ph-commons`, `org.apache.tika:tika-bom`,
  `org.apache.commons:commons-collections4`, `org.jsoup:jsoup`


## [1.2.0] - 2026-07-31

### Changed
- Require Java 17.
- Upgrade Wakamiti Engine, JMeter Java DSL, Apache JMeter, MockServer and their managed transitive dependencies.
- Use the standard Apache Tika parser package after the JMeter Java DSL upgrade.
- Publish an automatic module name instead of an explicit JPMS descriptor.


## [1.1.0] - 2024-12-11

### Changed
- Upgrade dependencies: `wakamiti-plugin-starter`


## [1.0.2] - 2024-09-18

### Fixed
- The baseURL truncated the path and only considered the host part.


## [1.0.1] - 2024-09-16

### Fixed
- Errors are correctly captured when comparing the status code.
- `org.codehaus.groovy:*` dependencies are excluded.

## [1.0.0] - 2024-09-09

- Initial release




[1]: <https://keepachangelog.com/en/>
[2]: <https://semver.org>
