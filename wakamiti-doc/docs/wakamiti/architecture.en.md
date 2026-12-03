---
title: Architecture
date: 2022-09-20
slug: /en/wakamiti/architecture
---


---
## Table of contents

---


## Global options

Wakamiti's configuration is set up via `yaml` file located in the test directory. By default, Wakamiti searches for the 
file named `wakamiti.yaml`.


### `wakamiti.resourceTypes`
- Type: `string` *required*

Sets the resource type of the test scenarios. Currently only `gherkin` is available.

Example:
```yaml
wakamiti:
  resourceTypes: gherkin
```


### `wakamiti.language`
- Type: `locale` 
- Default: `en`

Sets the language of the test scenarios.


### `wakamiti.resourcePath`
- Type: `file`
- Default: `.` (path where the configuration file is located)

Sets the path where the test files are located.

Example:
```yaml
wakamiti:
  resourcePath: /other/path
```


### `wakamiti.outputFilePath`
- Type: `file`
- Default: `wakamiti.json` (in the current directory)

Sets the results file directory.

The output path may contain the following replacement placeholders:

| placeholder | replacement             |
|-------------|-------------------------|
| `%YYYY%`    | year (4 digits)         |
| `%YY%`      | year (2 digits)         |
| `%MM%`      | month                   |
| `%DD%`      | day of month            |
| `%hh%`      | hour (24H)              |
| `%mm%`      | minutes                 |
| `%ss%`      | seconds                 |
| `%sss%`     | milliseconds (3 digits) |
| `%DATE%`    | `%YYYY%%MM%%DD%`        |
| `%TIME%`    | `%hh%%mm%%ss%%sss%`     |
| `%execID%`  | unique execution        |

Example:
```yaml
wakamiti:
  outputFilePath: result/wakamiti.json
```


### `wakamiti.generateOutputFile`
- Type: `boolean`
- Default: `true`

Specifies whether the output JSON file is generated.

Example:
```yaml
wakamiti:
  generateOutputFile: false
```


### `wakamiti.outputFilePerTestCase`
- Type: `boolean`
- Default: `false`

Specifies whether an output file should be created for each test case. If enabled, the value of `wakamiti.outputFilePath` 
is the destination directory and the filename is the test case ID itself.

Example:
```yaml
wakamiti:
  outputFilePerTestCase: true
```


### `wakamiti.outputFilePerTestCasePath`
- Type: `file`

Sets the output directory used when `wakamiti.outputFilePerTestCase` is enabled.

Example:
```yaml
wakamiti:
  outputFilePerTestCase: true
  outputFilePerTestCasePath: result/by-test-case
```


### `wakamiti.tagFilter`
- Type: `string`

Filter out scenarios tagged with the specified [expression](https://cucumber.io/docs/cucumber/api/#tag-expressions).

Example:
```yaml
wakamiti:
  tagFilter: not Ignore
```


### `wakamiti.idTagPattern`
- Type: `regex`
- Default: `ID([\w-]+)`

Specifies the tag pattern of scenario identifiers. Must be a valid regular expression.

Example:
```yaml
wakamiti:
  idTagPattern: ([0-9]+)
```


### `wakamiti.strictTestCaseID`
- Type: `boolean`
- Default: `false`

Sets whether the plan executor should assert that each test case is properly annotated with a tag 
matching the pattern from  `idTagPattern`. If enabled and some test cases do not satisfy this requirement, the 
executor will stop resulting in an error.

Example:
```yaml
wakamiti:
  strictTestCaseID: true
```


### `wakamiti.dryRun`
- Type: `boolean`
- Default: `false`

Sets whether Wakamiti should run in dry-run mode. If enabled, Wakamiti traverses and validates the execution plan
without running step implementations.

Output files and reports are still generated according to the configured options.

Example:
```yaml
wakamiti:
  dryRun: true
```


### `wakamiti.stopExecutionOnError`
- Type: `boolean`
- Default: `false`

Controls whether Wakamiti should stop the remaining execution when the engine records an internal `ERROR`.
Application-level `FAILED` results do not trigger this early stop.

Example:
```yaml
wakamiti:
  stopExecutionOnError: false
```


### `wakamiti.includeFilteredTestCases`
- Type: `boolean`
- Default: `false`

Specifies whether scenarios filtered out by `wakamiti.tagFilter` are still included in the execution plan as `SKIPPED`.

Example:
```yaml
wakamiti:
  tagFilter: not Ignore
  includeFilteredTestCases: true
```


### `wakamiti.launcher.modules`
- Type: `string[]`

Sets the modules to be used during tests. These modules are Maven artifacts located in a 
[repository indicated in the configuration](#mavenfetcher-remoterepositories). They must be specified using the pattern 
`<groupId>:<artifactId>:<version>`.

Example:
```yaml
wakamiti:
  launcher:
    modules:
      - es.iti.wakamiti:wakamiti-rest:1.0.0
      - es.iti.wakamiti:wakamiti-db:1.0.0
      - mysql:mysql-connector-java:8.0.28
```


### `wakamiti.report.generation`
- Type: `boolean`
- Default: `true`

Specifies whether the test result report is generated when the test is finished running.

Example:
```yaml
wakamiti:
  report: 
    generation: "false"
```


### `wakamiti.report.source`
- Type: `file`

Sets the source JSON file used as input to generate reports.

Example:
```yaml
wakamiti:
  report:
    source: result/wakamiti.json
```


### `wakamiti.redefinition.enabled`
- Type: `boolean`
- Default: `true`

Enables or disables the two-level abstraction mechanism (definition and implementation).

Example:
```yaml
wakamiti:
  redefinition:
    enabled: false
```

### `wakamiti.redefinition.definitionTag`
- Type: `string`
- Default: `definition`

Sets the tag to indicated that the **feature** is a [definition](#level-0-definition).

Example:
```yaml
wakamiti:
  redefinition:
    definitionTag: def
```


### `wakamiti.redefinition.implementationTag`
- Type: `string`
- Default: `implementation`

Sets the tag to indicated that the **feature** is a [implementation](#level-1-implementation).

Example:
```yaml
wakamiti:
  redefinition:
    implementationTag: impl
```


### `wakamiti.properties.hidden`
- Type: `string[]`

Specifies which [properties](#dynamic-properties) should be hidden in the test report.

Example:
```yaml
wakamiti:
  properties:
    hidden: 
      - token
      - credentials.password
```


### `wakamiti.log.path`
- Type: `file`

Specify the directory where a log file named `wakamiti-${yyyyMMddhhmmss}.log` will be created, where `${yyyyMMddhhmmss}` 
is the system date pattern. By default, the log is not created.

Example:
```yaml
wakamiti:
  log:
    path: results
```


### `wakamiti.log.perScenario`
- Type: `boolean`
- Default: `false`

When enabled together with [`wakamiti.log.path`](#wakamitilogpath), Wakamiti creates one log file per scenario instead
of a single execution log. Files are named `wakamiti-${yyyyMMddhhmmss}-${scenarioId}.log`.

Example:
```yaml
wakamiti:
  log:
    path: results
    perScenario: true
```


### `wakamiti.debug`
- Type: `boolean`
- Default: `false`

Only applies to the [CLI launcher](/en/wakamiti/launchers#wakamiti-cli). By default its console shows a progress bar and
a final summary instead of the per-step log. When enabled, the full log output is shown instead (same as the
[`--debug`](/en/wakamiti/launchers#-d---debug) option).

Example:
```yaml
wakamiti:
  debug: true
```


### `wakamiti.color`
- Type: `boolean`
- Default: `true`

Only applies to the [CLI launcher](/en/wakamiti/launchers#wakamiti-cli). Set to `false` to disable colors in its console
progress bar and summary (same as the [`--no-color`](/en/wakamiti/launchers#--no-color) option).

Example:
```yaml
wakamiti:
  color: false
```


### `wakamiti.log.level`
- Type: `string`
- Default: `info`

Sets the log level. Depending on the level indicated, more or less information will be displayed or omitted.
Possible values are: `info`, `error`, `fatal`, `warning`, `debug`, `trace`.
[See more](https://unpocodejava.com/2011/01/17/niveles-log4j/)

Example:
```yaml
wakamiti:
  log:
    level: debug
```


### `wakamiti.logs.ansi.enabled`
- Type: `boolean`
- Default: `true`

Sets whether the console logs should use [ANSI escape codes](https://en.wikipedia.org/wiki/ANSI_escape_code).

Example:
```yaml
wakamiti:
  logs:
    ansi:
      enabled: true
```


### `wakamiti.logs.ansi.styles.*`
- Type: `string`

Overrides ANSI style mappings used in console logs. This is an advanced option for customizing log colors/styles.

Example:
```yaml
wakamiti:
  logs:
    ansi:
      styles:
        keyword: blue
        source: faint
        stepResult:
          FAILED: red,bold
```


### `wakamiti.logs.showLogo`
- Type: `boolean`
- Default: `true`

Determines whether the Wakamiti logo is displayed in the console logs at the start of execution.

Example:
```yaml
wakamiti:
  logs:
    showLogo: true
```


### `wakamiti.logs.showStepSource`
- Type: `boolean`
- Default: `false`

Specifies whether the source location of each step is displayed in console logs.

Example:
```yaml
wakamiti:
  logs:
    showStepSource: true
```


### `wakamiti.logs.showElapsedTime`
- Type: `boolean`
- Default: `true`

Sets whether elapsed times are displayed in the console logs.

Example:
```yaml
wakamiti:
  logs:
    showElapsedTime: true
```


### `wakamiti.junit.treatStepsAsTests`
- Type: `boolean`
- Default: `false`

Specifies whether each step should be reported as a test when using Wakamiti's JUnit runner (to make JUnit derived 
reports and results more relevant).

Example:
```yaml
wakamiti:
  junit:
    treatStepsAsTests: true
```


### `wakamiti.executionID`
- Type: `string`

Sets a fixed execution identifier. If not set, Wakamiti generates a unique ID automatically.

Example:
```yaml
wakamiti:
  executionID: CI-20260618-001
```


### `wakamiti.workingDir`
- Type: `file`
- Default: `.`

Sets the working directory used to resolve relative paths.

Example:
```yaml
wakamiti:
  workingDir: /workspace/tests
```


### `wakamiti.nonRegisteredStepProviders`
- Type: `string[]`

It allows you to dynamically include step providers without them being part of a plugin. This allows ad hoc steps to be 
created for the needs of the specific project being tested.

Example:
```yaml
wakamiti:
  nonRegisteredStepProviders:
    - com.example.CustomSteps
```


### `mavenFetcher.remoteRepositories`
- Type: `URL[]`

Sets remote repositories.

Example:
```yaml
mavenFetcher:
  remoteRepositories: https://repo.maven.apache.org/maven2;file:///home/user/.m2/repository
```


### `mavenFetcher.localRepository`
- Type: `file`

Sets the local repository directory.

Example:
```yaml
mavenFetcher:
  localRepository: /usr/mvn-repo
```



## Feature options

In addition to the global configuration, specific properties can be included in each feature file.


### `language`
- Type: `locale`
- Default: `en`

Sets the language (identified by means of the standard 
[ISO 639-1](https://en.wikipedia.org/wiki/List_of_ISO_639-1_codes)) which be used to write the test steps.

Example:
```gherkin
# language: es
Feature: ...
```


### `dataFormatLanguage`
- Type: `locale`
- Default: `en`

Specifies the language (identified by [ISO 639-1](https://en.wikipedia.org/wiki/List_of_ISO_639-1_codes)) in which the 
step parameter values are to be written, in cases where localised formats are accepted, such as dates and numbers with 
separators.

Example:
```gherkin
# language: es
# dataFormatLanguage: en  
Feature: ...
```


### `modules`
- Type: `string[]`

Restricts the steps to be used in a file to avoid possible expression conflicts between multiple plugins that are not 
designed to work together.

Example:
```gherkin
#modules: database-steps, rest-steps
Feature: ...
```


### `redefinition.stepMap`
- Type: `integer[]`

When a test case is represented both at definition and implementation levels, this property
declares the correspondence between definition steps and implementation steps. Otherwise, a default 
one-to-one correspondence would be used.

The value of this property must be a list of numbers split by `-` , being each one the number 
of implementation steps corresponding to the definition step at that position. For instance, the 
value `1-2-1` implies the following correspondence:

| definition  | implementation | 
|-------------|----------------|
| 1           | 1              |
| 2           | 2,3            |
| 3           | 4              |

Note that this property must be defined in the implementation section, above the proper scenario. In addition to this, 
the scenario must have a unique identifier.

Example:
```gherkin
@implementation
Feature: ...

  
# redefinition.stepMap: 2-1-2  
@ID-43242   
Scenario: ...
```


## Data types


### `text`
Any text enclosed in quotes with `''`.

Example: `'sample text'`.


### `word`
Any word (supports hyphens).

Example: `AB_C-1D`.


### `file`
A local file path (relative or absolute).

Example: `'dir/file.yaml'`.


### `url`
Example: `https://localhost/test`.


### `integer`
Example: `14`.


### `decimal`
Example: `14.5`.


### `date`
A date in format `yyyy-MM-dd`. 

Example: `'2022-02-22'`.


### `time`
A time in format `hh:mm`, `hh:mm:ss` or `hh:mm:ss.SSS`. 

Example: `'12:05:06.468'`.


### `datetime`
A datetime in format `yyyy-MM-ddThh:mm`, `yyyy-MM-ddThh:mm:ss` or `yyyy-MM-ddThh:mm:ss.SSS`. 

Example: 
`'2022-02-22T12:05:06.468'`.


### `duration`

A text fragment that translates to a duration in the format 
`~x~ (nanosecond|microsecond|millisecond|second|minute|hour|day)(s)`, where `~x~` is an integer.

Example: `3 seconds`.


### `text-assertion`
Text comparator. [See more](#comparators). 

Example: `is equal to 'something'`.


### `long-assertion`
Integer comparator. [See more](#comparators). 

Example: `is greater than or equal to 13`.


### `float-assertion`
Decimal comparator. [See more](#comparators). 

Example: `is less than or equal to 10.02`.


### `document`
Text block located on the next line of the step description.
[See more](https://cucumber.io/docs/gherkin/reference/#doc-strings). 

Example:
```gherkin
"""
multiline
text
"""
```


### `table`
Data table located on the next line of the step description.
[See more](https://cucumber.io/docs/gherkin/reference/#data-tables).

Example:
```gherkin
| USER  | STATE | BLOCKING_DATE |
| user1 | 2     | <null>        |
```



## Comparators

Text snippets that translate into matchers for different data types, reusable at any step. The available comparator 
types are:
- `text-assertion`
- `integer-assertion`
- `long-assertion`
- `decimal-assertion`


### `is (not) (equal to) ~x~` 
Type: numeric and text. It also supports the variants `is (equal to) ~x~ \(ignoring case\)` and
`is (equal to) ~x~ \(ignoring whitespace\)` for text type comparators and the negative version.

#### Examples
```
is 14
```
```
is equal to 22
```
```
is equal to 'algo'
```
```
is 'something'
```
```
is equal to 'somEthing' (ignoring case)
```
```
is equal to ' something ' (ignoring whitespace)
```
```
is not equal to 14
```


### `is (not) (greater|less) than ~x~`
Type: numeric. It also supports decimals and the negative version.

#### Examples
```
is greater than 14
```
```
is greater than 14.3
```
```
is less than 14
```
```
is less than 14.3
```
```
is not greater than 14
```


### `is (not) (greater|less) or equal to ~x~`
Type: numeric. It also supports decimals and the negative version.

#### Examples
```
is greater or equal to 14
```
```
is greater or equal to 14.3
```
```
is less or equal to 14
```
```
is less or equal to 14.3
```
```
is not greater or equal to 14
```


### `(does not) start(s) with ~x~`
Type: text. It also supports the variants `starts with ~x~ \(ignoring case\)` and the negative version.

#### Examples
```
starts with 'something'
```
```
starts with 'somEthing' (ignoring case)
```
```
does not start with 'something'
```


### `(does not) end(s) with ~x~`
Type: text. It also supports the variants `ends with ~x~ \(ignoring case\)` and the negative version.

#### Examples
```
ends with 'something'
```
```
ends with 'somEthing' (ignoring case)
```
```
does not end with 'something'
```


### `(does not) contain(s) ~x~`
Type: text. It also supports the variants `contains ~x~ \(ignoring case\)` and the negative version.

#### Examples
```
contains 'something'
```
```
contains 'somEthing' (ignoring case)
```
```
does not contain 'something'
```


### `is (not) null`
Type: numeric and text. It also supports the negative version.

#### Examples
```
is null
```
```
is not null
```


### `is (not) empty`
Type: numeric and text. It also supports the negative version.

#### Examples
```
is empty
```
```
is not empty
```


### `is (not) null or empty`
Type: numeric and text. It also supports the negative version.

#### Examples
```
is null or empty
```
```
is not null or empty
```



### Lifecycle hooks (`@Before`, `@After`)

Wakamiti reserves these tags for setup and teardown scenarios:

- `@Before`: runs at the beginning of the feature.
- `@After`: runs at the end of the feature.

Behavior:

- They are declared as `Scenario` blocks.
- They do not inherit `Background` steps.
- They appear in output/reports, but they are excluded from functional test-case aggregate results.
- They are excluded from strict functional ID validation (`strictTestCaseID`).
- If a feature has no executable functional scenarios after filtering, its `@Before`/`@After` hooks are skipped.
- They follow the `wakamiti.stopExecutionOnError` policy.



## Dynamic properties

Wakamiti allows the use of dynamic properties to easily pass information to scenario execution using the syntax 
`${[property description]}`.

The `[property description]` depends on the type of property to be applied.


### Global property

Get the value of a global property using the syntax `${[name]}`, where `[name]` is the name of a property present in the 
Wakamiti configuration.

#### Examples
Having the following configuration in the `wakamiti.yaml` file:
```yml
wakamiti:
  resourceTypes:
    - gherkin
    
  credentials:
    username: user
    password: s3cr3t
```

And having the following step:
```gherkin
Given the service uses the oauth authentication credentials '${credentials.username}':'${credentials.password}'
```

When executed, it would resolve as:
```gherkin
Given the service uses the oauth authentication credentials 'user':'s3cr3t'
```


### Step Result property

Get the result of a previous step using the syntax `${[step number]#[xpath/jsonpath/gpath expression]}`, where 
`[step number]` is the position of the step from which you want to retrieve the result, and 
`[xpath/jsonpath/gpath expression]` is the expression to optionally retrieve specific data if the result is a complex 
object, such as a xml, json or even text.


See more about [JSONPath][jsonpath], [XPath][xpath] or [GPath][gpath].

#### Examples
Assume that step `1` returns the following:
```json
{
  "headers": {
    "Content-type": "json/application",
    "Connection": "Keep-alive"
  },
  "body": {
    "items": [
      {
        "id": 4,
        "name": "Pepe"
      },
      {
        "id": 7,
        "name": "Ana"
      }
    ]
  },
  "statusCode": 200,
  "statusLine": "HTTP/1.1 200 OK"
}
```

We have the following step:
```gherkin
Then a user identified by '${1#$.body.items[0].id}' exists in the database table USERS
```

When executed, it would resolve as:
```gherkin
Then a user identified by '4' exists in the database table USERS
```


## Two abstraction levels

Wakamiti allows expressing the same functionality at **two abstraction levels**. This separation helps keep a
functional layer readable for business profiles and a technical layer oriented to automation.

* **Level 0: definition**
* **Level 1: implementation**

The idea is to separate **what** from **how**:

* **Definition** describes the expected functional behavior.
* **Implementation** describes how that behavior is expressed and executed in Wakamiti.

### When to use two levels

Using both levels is especially useful when:

* the functional team defines business scenarios but does not want to maintain technical steps;
* the technical team needs reusable low-level steps for automation;
* you want to keep traceability between a functional expectation and its real execution.

### Level 0: definition

At definition level, scenarios are focused on describing business behavior in a clear and readable way. Their steps can
be written in free text and do not need to be associated with code.

This level is intended for functional profiles, such as *product owners* or people who know operation behavior, but not
necessarily the technical details of Wakamiti.

### Level 1: implementation

At implementation level, scenarios already use concrete steps that must be supported by Wakamiti through code or
plugins.

This level is intended for people who know the tool and need to automate or maintain scenario execution.

### Relationship between both levels

When both levels are used, an implementation scenario can be associated with a definition scenario. In this way, the
same functionality can be expressed in two complementary layers:

* a functional layer, closer to business;
* a technical layer, oriented to automation.

However, an implementation can also exist without an associated definition when a purely technical test is needed.

### How each feature or scenario type is identified

Wakamiti distinguishes both levels through tags:

* the **definition** tag is configured with [`wakamiti.redefinition.definitionTag`](#wakamitiredefinitiondefinitiontag).
* the **implementation** tag is configured with
  [`wakamiti.redefinition.implementationTag`](#wakamitiredefinitionimplementationtag).

If one of these tags is declared on a **feature**, all its scenarios are marked with that same type.

If a scenario has neither definition tag nor implementation tag, Wakamiti considers it an **implementation scenario**.

### Definition-to-implementation correspondence

When an implementation represents the same functionality as a definition, both scenarios must share the same identifier
(ID tag), for example:

```gherkin
@ID-example-01
```

The pattern of that identifier is controlled with [`wakamiti.idTagPattern`](#wakamitiidtagpattern).

In the implementation scenario, the mapping between steps is declared with
[`redefinition.stepMap`](#redefinitionstepmap):

```gherkin
@implementation
Feature: Two-level feature example

  @ID-example-01
  # redefinition.stepMap: 2-1-2
  Scenario: Two-level scenario example
    Given level 1 step 1
    And level 1 step 2
    When level 1 step 3
    Then level 1 step 4
    And level 1 step 5
```

Its corresponding definition could be:

```gherkin
@definition
Feature: Two-level feature example

  @ID-example-01
  Scenario: Two-level scenario example
    Given level 0 step 1
    When level 0 step 2
    Then level 0 step 3
```

In this case, the level 0 scenario has 3 steps, so [`redefinition.stepMap`](#redefinitionstepmap) also has 3 elements:
`2-1-2`.

This means:

* the first level 0 step corresponds to 2 level 1 steps;
* the second level 0 step corresponds to 1 level 1 step;
* the third level 0 step corresponds to 2 level 1 steps.

The relationship between both scenarios would be:

```text
Given level 0 step 1
  Given level 1 step 1
  And level 1 step 2

When level 0 step 2
  When level 1 step 3

Then level 0 step 3
  Then level 1 step 4
  And level 1 step 5
```

#### Another example

Now suppose the following level 0 and level 1 scenarios:

```gherkin
@ID-example-02
Scenario: Two-level scenario example
  Given level 0 step 1
  When level 0 step 2
  Then level 0 step 3
  And level 0 step 4
```

```gherkin
@ID-example-02
# redefinition.stepMap: 2-1-1-1
Scenario: Two-level scenario example
  Given level 1 step 1
  And level 1 step 2
  When level 1 step 3
  Then level 1 step 4
  And level 1 step 5
```

Since the level 0 scenario has 4 steps, [`redefinition.stepMap`](#redefinitionstepmap) must also have 4 elements.

The relationship between steps would be:

```text
Given level 0 step 1
  Given level 1 step 1
  And level 1 step 2

When level 0 step 2
  When level 1 step 3

Then level 0 step 3
  Then level 1 step 4

And level 0 step 4
  And level 1 step 5
```

#### Mapping rules (`stepMap`)

* The **Background** block of a **level 0 (definition)** feature is ignored during redefinition.
* Steps defined in the **Background** block must not be considered when building `stepMap`.
* If you define `stepMap`, the number of elements must match the total number of steps in the level 0 scenario,
  excluding **Background** steps.
* If you define `stepMap`, the sum of all its values must match the total number of steps in the level 1 scenario.
* Since the relation between steps is **1..n**, `stepMap` values must always be greater than 0.
* The reserved keyword at the beginning of each step (`Given`, `When`, `Then`, `And`, etc.) does not affect
  functionality or step relation in Wakamiti.



[jsonpath]: https://goessner.net/articles/JsonPath/
[xpath]: https://en.wikipedia.org/wiki/XPath (XPath)
[gpath]: https://accenture.github.io/bdd-for-all/GPATH.html (GPath)
