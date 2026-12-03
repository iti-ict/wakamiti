

A report generator in `HTML` format with the tests results.

## Install


Include the module in the corresponding section.

```text tabs=coord name=yaml copy=true
es.iti.wakamiti:html-report-wakamiti-plugin:2.11.0
```

```text tabs=coord name=maven copy=true
<dependency>
  <groupId>es.iti.wakamiti</groupId>
  <artifactId>html-report-wakamiti-plugin</artifactId>
  <version>2.11.0</version>
</dependency>
```


## Viewer filters

The viewer search field accepts multiple chip filters. Type text and press `Enter` or `,` to add it. Every positive filter must match the scenario content (including tags); a filter starting with `!` excludes matches. Select a chip and press `Delete` or `Backspace` to remove it.

## Options


###  `htmlReport.output`
- Type: `file`
- Default: `wakamiti.html`

The (relative) path and name of the generated file.

Example:
```yaml
htmlReport:
  output: my-cucumber-report.html
```


###  `htmlReport.title`
- Type: `string`

Sets the title shown in the report.

Example:
```yaml
htmlReport:
  title: "Wakamiti v11"
```


### `htmlReport.extra_info.<key>`
- Type: `property[]`

Adds extra information to the report header. Any number of key-value pairs can be defined.

Example:
```yaml
htmlReport:
  extra_info:
    environment: staging
    version: 3.0.0
```


###  `htmlReport.css`
- Type: `file`

Specifies the path to a css file that defines the appearance of the html report.

Example:
```yaml
htmlReport:
  css: Wakamiti.css
```
