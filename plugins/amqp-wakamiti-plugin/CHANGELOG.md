# CHANGELOG

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog][1],
and this project adheres to [Semantic Versioning][2].


## [Unreleased]

### Changed
- Upgrade dependencies to fix known vulnerabilities: `com.rabbitmq:amqp-client`, `tools.jackson.core:jackson-core`


## [2.11.0] - 2026-09-10

### Changed
- Upgrade dependencies: `org.apache.qpid:qpid-jms-client`, `com.rabbitmq:amqp-client`, `com.google.guava:guava`,
  `io.netty:netty-bom`, `tools.jackson.core:jackson-core`, `org.bouncycastle:bcprov-jdk18on`


## [2.10.0] - 2026-07-31

### Changed
- Require Java 17.
- Upgrade Wakamiti Engine, Apache Qpid, RabbitMQ Client, Netty, Guava and the test dependencies.
- Adapt AMQP 0-9-1 connection setup to the current RabbitMQ Client API.
- Publish an automatic module name instead of an explicit JPMS descriptor.


## [2.9.1] - 2024-04-02

### Fixed
- Debug logging for AMQP received messages and buffered queue contents when message assertions time out.


## [2.9.0] - 2026-04-01

### Added
- New JSON assertion steps for partial comparison (`LOOSE`) from inline document and file.
- New JSON assertion steps for strict comparison in any order (`STRICT_ANY_ORDER`) from inline document and file.


## [2.8.0] - 2026-03-03

### Added
- AMQP protocol selection support (`AMQP_1_0` / `AMQP_0_9_1`) through `amqp.connection.protocol`.
- New step to define connection protocol.
- New step to purge a queue.
- New validation step to assert queue emptiness.


## [2.7.0] - 2024-12-11

### Changed
- Upgrade dependencies: `wakamiti-plugin-starter`


## [2.6.0] - 2024-09-09

### Added
- Duration data type

### Changed
- Upgrade dependencies: `wakamiti-plugin-starter`


## [2.5.0] - 2024-04-16

### Changed
- Upgrade dependencies: `wakamiti-plugin-starter`


## [2.4.0] - 2024-03-22

### Changed
- Upgrade dependencies: `wakamiti-plugin-starter`


## [2.3.3] - 2023-09-14

### Fixed
- Add dependency `junit:juni:4.13.2` to `dependencyManagement`


## [2.3.2] - 2023-09-11

### Changed
- Pom flatten mode


## [2.3.1] - 2023-09-08

### Changed
- Moved Bill of materials dependencies


## [2.3.0] - 2023-09-08

### Changed
- Upgrade dependencies: `es.iti.wakamiti:wakamiti-api`, `es.iti.wakamiti:wakamiti-core`


## [2.2.1] - 2023-07-27

### Fixed

- Api Groovy dependencies compatibility


## [2.2.0] - 2023-07-18

### Modified

- Change plugin nomenclature


## [2.1.1] - 2023-07-07

## Fixed

- Use absolute file paths based on working dir


## [2.1.0] - 2023-07-05

### Modified

- Use absolute file paths based on working dir


## [2.0.0] - 2023-05-22

### Modified

- Renamed packages to ```es.iti.wakamiti.*```


## [1.1.0] - 2021-09-17

### Modified

- Version aligned with `wakamiti-core:1.1.0`


## [1.0.0] - 2021-09-16

Initial release.


[1]: <https://keepachangelog.com/en/1.0.0/>
[2]: <https://semver.org>
