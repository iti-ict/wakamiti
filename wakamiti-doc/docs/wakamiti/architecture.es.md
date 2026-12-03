---
title: Arquitectura
date: 2022-09-20
slug: /wakamiti/architecture
---



---
## Tabla de contenido

---


## Configuración global

La configuración de Wakamiti se establece mediante un fichero `yaml` ubicado en el directorio de pruebas. Por defecto, 
Wakamiti buscará el fichero con el nombre `wakamiti.yaml`.

### `wakamiti.resourceTypes`
- Tipo: `string` *obligatorio*

Establece el tipo de recurso de los escenarios de prueba. Actualmente solo está disponible `gherkin`.

Ejemplo:
```yaml
wakamiti:
  resourceTypes: gherkin
```


### `wakamiti.language`
- Tipo: `locale`
- Por defecto: `en`

Establece el lenguaje de los escenarios de prueba.


### `wakamiti.resourcePath`
- Tipo: `file`
- Por defecto: `.` (ruta donde se encuentra el fichero de configuración)

Establece la ruta donde se encuentran los ficheros de las pruebas.

Ejemplo:
```yaml
wakamiti:
  resourcePath: /other/path
```


### `wakamiti.outputFilePath`
- Tipo: `file`
- Por defecto: `wakamiti.json` (en el directorio actual)

Establece el directorio de salida del fichero con el resultado de las pruebas.

La ruta puede contener las siguientes variables de sustitución:

| variable   | sustitución               |
|------------|---------------------------|
| `%YYYY%`   | año (4 dígitos)           |
| `%YY%`     | año (2 dígitos)           |
| `%MM%`     | mes                       |
| `%DD%`     | día de mes                |
| `%hh%`     | hora (formato 24H)        |
| `%mm%`     | minutos                   |
| `%ss%`     | segundos                  |
| `%sss%`    | milisegundos (3 dígitos)  |
| `%DATE%`   | `%YYYY%%MM%%DD%`          |
| `%TIME%`   | `%hh%%mm%%ss%%sss%`       |
| `%execID%` | ID único de ejecución     |

Ejemplo:
```yaml
wakamiti:
  outputFilePath: result/wakamiti.json
```


### `wakamiti.generateOutputFile`
- Tipo: `boolean`
- Por defecto: `true`

Indica si se genera el fichero JSON de salida.

Ejemplo:
```yaml
wakamiti:
  generateOutputFile: false
```


### `wakamiti.outputFilePerTestCase`
- Tipo: `boolean`
- Por defecto: `false`

Establece si se debe generar un fichero de salida por cada caso de test. En caso de activarse, el 
valor de `wakamiti.outputFilePath` será el directorio destini, y el nombre del fichero será el 
propio ID del caso de test.

Ejemplo:
```yaml
wakamiti:
  outputFilePerTestCase: true
```


### `wakamiti.outputFilePerTestCasePath`
- Tipo: `file`

Establece el directorio de salida cuando `wakamiti.outputFilePerTestCase` está activado.

Ejemplo:
```yaml
wakamiti:
  outputFilePerTestCase: true
  outputFilePerTestCasePath: result/by-test-case
```


### `wakamiti.tagFilter`
- Tipo: `string`

Filtra los escenarios etiquetados con la [expresión](https://cucumber.io/docs/cucumber/api/#tag-expressions) indicada. 

Ejemplo:
```yaml
wakamiti:
  tagFilter: not Ignore
```


### `wakamiti.idTagPattern`
- Tipo: `regex`
- Por defecto: `ID-(\w+)`

Establece el patrón de identificadores de los escenarios. Debe contener una expresión regular válida.

Ejemplo:
```yaml
wakamiti:
  idTagPattern: ([0-9]+)
```


### `wakamiti.strictTestCaseID`
- Tipo: `boolean`
- Por defecto: `false`

Establece si se debe asegurar que cada caso de test esté debidamente etiquetado con un valor
que cumpla con el patrón de `idTagPattern`. En caso de activarse y que no se cumpla dicha 
condición, la ejecución se detendrá con un error informando de ello.

Ejemplo:
```yaml
wakamiti:
  strictTestCaseID: true
```


### `wakamiti.dryRun`
- Tipo: `boolean`
- Por defecto: `false`

Establece si Wakamiti debe ejecutarse en modo dry-run. Si se activa, Wakamiti recorre y valida el plan de ejecución
sin ejecutar las implementaciones de los pasos.

Los ficheros de salida y los informes se siguen generando según las opciones configuradas.

Ejemplo:
```yaml
wakamiti:
  dryRun: true
```


### `wakamiti.stopExecutionOnError`
- Tipo: `boolean`
- Por defecto: `false`

Indica si Wakamiti debe detener la ejecución pendiente cuando se produzca un `ERROR` interno del motor.
Los resultados `FAILED` de aplicación no activan este corte anticipado.

Ejemplo:
```yaml
wakamiti:
  stopExecutionOnError: false
```


### `wakamiti.includeFilteredTestCases`
- Tipo: `boolean`
- Por defecto: `false`

Indica si los escenarios filtrados por `wakamiti.tagFilter` se incluyen igualmente en el plan como `SKIPPED`.

Ejemplo:
```yaml
wakamiti:
  tagFilter: not Ignore
  includeFilteredTestCases: true
```


### `wakamiti.launcher.modules`
- Tipo: `string[]`

Establece los módulos que serán utilizados durante las pruebas. Estos módulos son artefactos maven ubicados en un 
[repositorio indicado en la configuración](#mavenfetcher-remoterepositories). Se debe indicar con el patrón 
`<groupId>:<artifactId>:<version>`.

Ejemplo:
```yaml
wakamiti:
  launcher:
    modules:
      - es.iti.wakamiti:wakamiti-rest:1.0.0
      - es.iti.wakamiti:wakamiti-db:1.0.0
      - mysql:mysql-connector-java:8.0.28
```


### `wakamiti.report.generation`
- Tipo: `boolean`
- Por defecto: `true`

Indica si se generará el informe con el resultado de las pruebas al terminar la ejecución o no.

Ejemplo:
```yaml
wakamiti:
  report: 
    generation: "false"
```


### `wakamiti.report.source`
- Tipo: `file`

Establece el fichero JSON de origen que se usa como entrada para generar informes.

Ejemplo:
```yaml
wakamiti:
  report:
    source: result/wakamiti.json
```


### `wakamiti.redefinition.enabled`
- Tipo: `boolean`
- Por defecto: `true`

Activa o desactiva el mecanismo de dos niveles de abstracción (definición e implementación).

Ejemplo:
```yaml
wakamiti:
  redefinition:
    enabled: false
```


### `wakamiti.redefinition.definitionTag`
- Tipo: `string`
- Por defecto: `definition`

Establece la etiqueta para indicar que la **caracteristica** es una [definición](#nivel-0-definición).

Ejemplo:
```yaml
wakamiti:
  redefinition:
    definitionTag: def
```


### `wakamiti.redefinition.implementationTag`
- Tipo: `string`
- Por defecto: `implementation`

Establece la etiqueta para indicar que la **caracteristica** es una [implementación](#nivel-1-implementación).

Ejemplo:
```yaml
wakamiti:
  redefinition:
    implementationTag: impl
```


### `wakamiti.properties.hidden`
- Tipo: `string[]`

Establece las [propiedades](#propiedades-din%C3%A1micas) que permanecerán ocultas en el informe de pruebas.

Ejemplo:
```yaml
wakamiti:
  properties:
    hidden: 
      - token
      - credentials.password
```


### `wakamiti.log.path`
- Tipo: `file`

Establece el directorio donde se creará un fichero de log con nombre `wakamiti-${yyyyMMddhhmmss}.log`, donde 
`${yyyyMMddhhmmss}` es el patrón de la fecha del sistema. Por defecto no se creará el log.

Ejemplo:
```yaml
wakamiti:
  log:
    path: results
```


### `wakamiti.log.perScenario`
- Tipo: `boolean`
- por defecto: `false`

Cuando está activado y también se ha definido [`wakamiti.log.path`](#wakamitilogpath), Wakamiti crea un fichero de
log independiente por escenario en lugar de un único log de ejecución. Los ficheros se nombran como
`wakamiti-${yyyyMMddhhmmss}-${scenarioId}.log`.

Ejemplo:
```yaml
wakamiti:
  log:
    path: results
    perScenario: true
```


### `wakamiti.debug`
- Tipo: `boolean`
- por defecto: `false`

Solo aplica al [lanzador CLI](/wakamiti/launchers#wakamiti-cli). Por defecto su consola muestra una barra de progreso y
un resumen final en lugar del log paso a paso. Si se activa, se muestra la salida completa de logs (igual que la opción
[`--debug`](/wakamiti/launchers#-d---debug)).

Ejemplo:
```yaml
wakamiti:
  debug: true
```


### `wakamiti.color`
- Tipo: `boolean`
- por defecto: `true`

Solo aplica al [lanzador CLI](/wakamiti/launchers#wakamiti-cli). Si es `false`, desactiva los colores en la barra de
progreso y el resumen de su consola (igual que la opción [`--no-color`](/wakamiti/launchers#--no-color)).

Ejemplo:
```yaml
wakamiti:
  color: false
```


### `wakamiti.log.level`
- Tipo: `string`
- por defecto: `info`

Establece el nivel de los logs de wakamiti. Dependiendo del nivel indicado se mostrará u omitirá más o menos información.
Los posibles valores son: `info`, `error`, `fatal`, `warning`, `debug`, `trace`.
[Leer más](https://unpocodejava.com/2011/01/17/niveles-log4j/)

Ejemplo:
```yaml
wakamiti:
  log:
    level: debug
```


### `wakamiti.logs.ansi.enabled`
- Tipo: `boolean`
- por defecto: `true`

Establece si los logs por consola deben usar [códigos de control ANSI](https://en.wikipedia.org/wiki/ANSI_escape_code).

Ejemplo:
```yaml
wakamiti:
  logs:
    ansi:
      enabled: true
```


### `wakamiti.logs.ansi.styles.*`
- Tipo: `string`

Permite sobrescribir los estilos ANSI de la consola. Es una opción avanzada para personalizar colores y estilos del log.

Ejemplo:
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
- Tipo: `boolean`
- por defecto: `true`

Establece si se debe mostrar el logo de Wakamiti en los logs por consola al inicio de la ejecución.

Ejemplo:
```yaml
wakamiti:
  logs:
    showLogo: true
```


### `wakamiti.logs.showStepSource`
- Tipo: `boolean`
- por defecto: `false`

Indica si se muestra en consola la ubicación origen de cada paso.

Ejemplo:
```yaml
wakamiti:
  logs:
    showStepSource: true
```


### `wakamiti.logs.showElapsedTime`
- Tipo: `boolean`
- por defecto: `true`

Establece si se debe mostrar los tiempos transcurridos en los logs por consola.

Ejemplo:
```yaml
wakamiti:
  logs:
    showElapsedTime: true
```


### `wakamiti.junit.treatStepsAsTests`
- Tipo: `boolean`
- por defecto: `false`

Establece si, al usar el runner JUnit de Wakamiti, se debe notificar cada paso como test (para que 
los informes y resultados derivados de JUnit sean más relevantes). 

Ejemplo:
```yaml
wakamiti:
  junit:
    treatStepsAsTests: true
```


### `wakamiti.executionID`
- Tipo: `string`

Define un identificador fijo de ejecución. Si no se indica, Wakamiti genera uno único automáticamente.

Ejemplo:
```yaml
wakamiti:
  executionID: CI-20260618-001
```


### `wakamiti.workingDir`
- Tipo: `file`
- Por defecto: `.`

Establece el directorio de trabajo usado para resolver rutas relativas.

Ejemplo:
```yaml
wakamiti:
  workingDir: /workspace/tests
```


### `wakamiti.nonRegisteredStepProviders`
- Tipo: `string[]`

Permite incluir proveedores de pasos de forma dinámica, sin de que formen parte de ningún plugin. De esta manera, se 
pueden crear pasos ad hoc para necesidades del proyecto específico a testear.

Ejemplo:
```yaml
wakamiti:
  nonRegisteredStepProviders:
    - com.example.CustomSteps
```


### `mavenFetcher.remoteRepositories`
- Tipo: `URL[]`

Establece repositorios remotos.

Ejemplo:
```yaml
mavenFetcher:
  remoteRepositories: https://repo.maven.apache.org/maven2;file:///home/user/.m2/repository
```


### `mavenFetcher.localRepository`
- Tipo: `file`

Establece la ubicación del repositorio local.

Ejemplo:
```yaml
mavenFetcher:
  localRepository: /usr/mvn-repo
```



## Configuración de features

Adicionalmente, a la configuración global, se pueden incluir propiedades específicas en cada fichero feature.


### `language`
- Tipo: `locale`
- Por defecto: `en`

Establece el idioma (identificado mediante [ISO 639-1](https://en.wikipedia.org/wiki/List_of_ISO_639-1_codes))
en el que se va a escribir los escenarios del fichero.

Ejemplo:
```gherkin
# language: es
Feature: ...
```


### `dataFormatLanguage`
- Tipo: `locale`
- Por defecto: `en`

Establece el idioma (identificado mediante [ISO 639-1](https://en.wikipedia.org/wiki/List_of_ISO_639-1_codes))
en el que se va a escribir los valores de los parámetros de los pasos, en los casos en los que se acepten
formatos localizados, como el caso de fechas y números que usen separadores.

Ejemplo:
```gherkin
# language: es
# dataFormatLanguage: en  
Feature: ...
```


### `modules`
- Tipo: `string[]`

Restringe los pasos que se van a usar en un fichero, para evitar posibles conflictos de expresiones 
entre varios plugins que no se hayan diseñado para trabajar juntos.

Ejemplo:
```gherkin
#modules: database-steps, rest-steps
Feature: ...
```


### `redefinition.stepMap`
- Tipo: `integer[]`

Para los casos en los que un escenario esté representado a nivel de definición y de implementación, 
esta propiedad permite realizar la correspondencia entre los pasos de definición y de la implementación, 
en el caso que no sea una traslacion 1-a-1.

El valor debe ser una lista de números separada por `-`, en la que cada número indica la cantidad de pasos de 
implementación que corresponden al paso de definición de la misma posición. Por ejemplo, el valor `1-2-1`
implica la siguiente correspondencia:

| definición | implementación | 
|------------|----------------|
| 1          | 1              |
| 2          | 2,3            |
| 3          | 4              |

Esta propiedad se debe definir en la parte de la implementación, encima del escenario en cuestión.
Además, el escenario debe tener un identificador unívoco.

Ejemplo:
```gherkin
@implementation
Feature: ...

  
# redefinition.stepMap: 2-1-2  
@ID-43242   
Scenario: ...
```



## Tipos de datos


### `text`
Cualquier texto entrecomillado con `''`.

Ejemplo: `'texto de ejemplo'`.


### `word`
Cualquier palabra (admite guiones).

Ejemplo: `AB_C-1D`.


### `file`
Una ruta local (relativa o absoluta).

Ejemplo: `'dir/file.yaml'`.


### `url`
Ejemplo: `https://localhost/test`.


### `integer`
Un número entero. 

Ejemplo: `14`.


### `decimal`
Un número con decimales. 

Ejemplo: `14.5`.


### `date`
Una fecha con formato `yyyy-MM-dd`. 

Ejemplo: `'2022-02-22'`.


### `time`
Una hora con formato `hh:mm`, `hh:mm:ss` o `hh:mm:ss.SSS`. 

Ejemplo: `'12:05:06.468'`.


### `datetime`
Una fecha y hora con formato `yyyy-MM-ddThh:mm`, `yyyy-MM-ddThh:mm:ss` o `yyyy-MM-ddThh:mm:ss.SSS`. 

Ejemplo: `'2022-02-22T12:05:06.468'`.


### `duration`
Un fragmento de texto que se traduce en una duración, con formato 
`~x~ (nanosegundo|micrasegundo|milisegundo|segundo|minuto|hora|día)(s)` donde `~x~` es un número entero.

Ejemplo: `3 segundos`.


### `text-assertion`
Comparador de textos. [Ver más](#comparadores). 

Ejemplo: `es igual a 'algo'`.


### `long-assertion`
Comparador de números enteros. [Ver más](#comparadores). 

Ejemplo: `es igual o mayor que 13`.


### `float-assertion`
Comparador de números decimales. [Ver más](#comparadores). 

Ejemplo: `es igual o menor que 10.02`.


### `document`
Bloque de texto ubicado en la siguiente línea de la descripción del paso. 
[Ver más](https://cucumber.io/docs/gherkin/reference/#doc-strings). 

Ejemplo:
```gherkin
"""
Un texto 
multilínea
"""
```


### `table`
Tabla de datos ubicada en la siguiente línea de la descipción del paso.
[Ver más](https://cucumber.io/docs/gherkin/reference/#data-tables).

Ejemplo:
```gherkin
| USER  | STATE | BLOCKING_DATE |
| user1 | 2     | <null>        |
```



## Comparadores

Fragmentos de texto que se traducen en comparadores para distintos tipos de datos, reutilizables en cualquier paso.
Los tipos de comparadores disponibles son:
- `text-assertion`
- `integer-assertion`
- `long-assertion`
- `decimal-assertion`


### `(no) es (igual a) ~x~` 
Tipo: numérico y texto. También admite las variantes `es (igual a) ~x~ \(sin distinguir mayúsculas\)` y 
`es (igual a) ~x~ \(ignorando espacios\)` para las comparaciones de tipo texto, y la versión en negativo.

#### Ejemplos
```
es 14
```
```
es igual a 22
```
```
es igual a 'algo'
```
```
es 'algo'
```
```
es igual a 'aLgo' (sin distinguir mayúsculas)
```
```
es igual a ' algo ' (ignorando espacios)
```
```
no es igual a 14
```


### `(no) es (mayor|menor) que ~x~`
Tipo: numérico. También admite decimales y la versión en negativo.

#### Ejemplos
```
es mayor que 14
```
```
es mayor que 14.3
```
```
es menor que 14
```
```
es menor que 14.3
```
```
no es mayor que 14
```


### `(no) es (mayor|menor) o igual que ~x~`
Tipo: numérico. También admite decimales y la versión en negativo.

#### Ejemplos
```
es mayor o igual que 14
```
```
es mayor o igual que 14.3
```
```
es menor o igual que 14
```
```
es menor o igual que 14.3
```
```
no es mayor o igual que 14
```


### `(no) empieza por ~x~`
Tipo: texto. También admite la variante `empieza por ~x~ \(sin distinguir mayúsculas\)`, y la versión en negativo.

#### Ejemplos
```
empieza por 'algo'
```
```
empieza por 'aLgo' (sin distinguir mayúsculas)
```
```
no empieza por 'algo'
```


### `(no) acaba en ~x~`
Tipo: texto. También admite la variante `acaba en ~x~ \(sin distinguir mayúsculas\)`, y la versión en negativo.

#### Ejemplos
```
acaba en 'algo'
```
```
acaba en 'aLgo' (sin distinguir mayúsculas)
```
```
no acaba en 'algo'
```


### `(no) contiene ~x~`
Tipo: texto. También admite la variante `contiene ~x~ \(sin distinguir mayúsculas\)`, y la versión en negativo.

#### Ejemplos
```
contiene 'algo'
```
```
contiene 'aLgo' (sin distinguir mayúsculas)
```
```
no contiene 'algo'
```


### `(no) es nulo`
Tipo: numérico y texto. También admite la versión en negativo.

#### Ejemplos
```
es nulo
```
```
no es nulo
```


### `(no) está vacío`
Tipo: numérico y texto. También admite la versión en negativo.

#### Ejemplos
```
está vacío
```
```
no está vacío
```


### `(no) es nulo o está vacío`
Tipo: numérico y texto. También admite la versión en negativo.

#### Ejemplos
```
es nulo o está vacío
```
```
no es nulo o está vacío
```



## Hooks de ciclo de vida (`@Before`, `@After`)

Wakamiti reserva estos tags para escenarios de preparación y limpieza:

- `@Before`: se ejecuta al inicio de la *feature*.
- `@After`: se ejecuta al final de la *feature*.

Comportamiento:

- Se definen como `Escenario`.
- No heredan pasos de `Antecedentes`.
- Se muestran en salida/reportes, pero no cuentan como casos funcionales en los agregados de resultado.
- No se validan como IDs funcionales en `strictTestCaseID`.
- Si una *feature* no tiene escenarios funcionales ejecutables tras filtros, sus hooks `@Before`/`@After` se omiten.
- Siguen la política de parada de `wakamiti.stopExecutionOnError`.



## Propiedades dinámicas

Wakamiti permite el uso de propiedades dinámicas con las que facilitar el paso de información a la ejecución de los 
escenarios mediante la sintaxis `${[descripción de la propiedad]}`.

La `[descripción de la propiedad]` dependerá del tipo de propiedad que se desea aplicar. 


### Propiedad global

Obtener el valor de una propiedad global, mediante la sintaxis `${[name]}`, donde `[name]` es el nombre de una propiedad 
que esté presente en la configuración de Wakamiti. 

#### Ejemplos
Tenemos la siguiente configuración en el fichero `wakamiti.yaml`:

```yml
wakamiti:
  resourceTypes:
    - gherkin
    
  credentials:
    username: user
    password: s3cr3t
```

Tenemos el siguiente paso:
```gherkin
Dado que el servicio usa autenticación oauth con las credenciales '${credentials.username}':'${credentials.password}'
```

Al ejecutarse, se resolvería como:
```gherkin
Dado que el servicio usa autenticación oauth con las credenciales 'user':'s3cr3t'
```


### Propiedad de resultado

Obtener el resultado de un paso anterior, mediante la sintaxis `${[número del paso]#[expresión xpath/jsonpath/gpath]}`,
donde `[número de paso]` es la posición del paso del cuál se quiere recuperar el resultado, y 
`[expresión xpath/jsonpath/gpath]` es la expresión para recuperar, de forma opcional, un dato concreto cuando el 
resultado es un objeto complejo, como un xml, un json o incluso un texto. 

Ver más sobre [JSONPath][jsonpath], [XPath][xpath] o [GPath][gpath].

#### Ejemplos
Supongamos que el paso `1` devuelve lo siguiente:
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

Tenemos el siguiente paso:
```gherkin
Entonces un usuario identificado por '${1#$.body.items[0].id}' existe en la tabla de BBDD USERS
```

Al ejecutarse, se resolvería como:
```gherkin
Entonces un usuario identificado por '4' existe en la tabla de BBDD USERS
```


## Dos niveles de abstracción

Wakamiti permite expresar una misma funcionalidad en **dos niveles de abstracción**. Esta separación ayuda a mantener
una capa funcional legible para perfiles de negocio y otra capa técnica orientada a automatización.

* **Nivel 0: definición**
* **Nivel 1: implementación**

La idea es separar el **qué** del **cómo**:

* La **definición** describe el comportamiento funcional esperado.
* La **implementación** describe cómo se expresa y ejecuta ese comportamiento en Wakamiti.

### Cuándo usar dos niveles

Usar ambos niveles es especialmente útil cuando:

* el equipo funcional define escenarios de negocio, pero no quiere mantener pasos técnicos;
* el equipo técnico necesita pasos reutilizables de bajo nivel para automatizar;
* quieres mantener trazabilidad entre una expectativa funcional y su ejecución real.

### Nivel 0: definición

En el nivel de definición, los escenarios están orientados a describir el comportamiento de negocio de forma clara y
legible. Sus pasos pueden escribirse en texto libre y no tienen por qué estar asociados a código.

Este nivel está pensado para perfiles funcionales, como *product owners* o personas que conocen el comportamiento de la
operación, pero no necesariamente los detalles técnicos de Wakamiti.

### Nivel 1: implementación

En el nivel de implementación, los escenarios ya utilizan pasos concretos que sí deben estar soportados por Wakamiti
mediante código o plugins.

Este nivel está orientado a quienes conocen la herramienta y necesitan automatizar o mantener la ejecución de los
escenarios.

### Relación entre ambos niveles

Cuando se usan ambos niveles, un escenario de implementación puede estar asociado a un escenario de definición. Así, una
misma funcionalidad puede expresarse en dos capas complementarias:

* una capa funcional, más cercana al negocio;
* una capa técnica, orientada a la automatización.

No obstante, una implementación también puede existir sin definición asociada cuando se necesita una prueba puramente
técnica.

### Cómo se identifica cada tipo de feature o escenario

Wakamiti distingue ambos niveles mediante tags:

* el tag de **definición** se configura con [`wakamiti.redefinition.definitionTag`](#wakamitiredefinitiondefinitiontag).
* el tag de **implementación** se configura con
[`wakamiti.redefinition.implementationTag`](#wakamitiredefinitionimplementationtag).

Si uno de estos tags se declara sobre una **feature**, todos sus escenarios quedan marcados con ese mismo tipo.

Si un escenario no tiene ni tag de definición ni tag de implementación, Wakamiti lo considera **un escenario de
implementación**.

### Correspondencia entre definición e implementación

Cuando una implementación representa la misma funcionalidad que una definición, ambos escenarios deben compartir el
mismo identificador (tag de ID), por ejemplo:

```gherkin
@ID-ejemplo-01
```

El patrón de ese identificador se controla con [`wakamiti.idTagPattern`](#wakamitiidtagpattern).

En el escenario de implementación, el mapeo entre pasos se declara con [`redefinition.stepMap`](#redefinitionstepmap):

```gherkin
# language: es
@implementation
Característica: Ejemplo de característica en dos niveles

  @ID-ejemplo-01
  # redefinition.stepMap: 2-1-2
  Escenario: Ejemplo de escenario en dos niveles
    Dado paso 1 nivel 1
    Y paso 2 nivel 1
    Cuando paso 3 nivel 1
    Entonces paso 4 nivel 1
    Y paso 5 nivel 1
```

Y su definición correspondiente podría ser:

```gherkin
# language: es
@definition
Característica: Ejemplo de característica en dos niveles

  @ID-ejemplo-01
  Escenario: Ejemplo de escenario en dos niveles
    Dado paso 1 nivel 0
    Cuando paso 2 nivel 0
    Entonces paso 3 nivel 0
```

En este caso, el escenario de nivel 0 tiene 3 pasos, por lo que [`redefinition.stepMap`](#redefinitionstepmap) también
tiene 3 elementos: `2-1-2`.

Esto significa:

* el primer paso de nivel 0 se corresponde con 2 pasos de nivel 1;
* el segundo paso de nivel 0 se corresponde con 1 paso de nivel 1;
* el tercer paso de nivel 0 se corresponde con 2 pasos de nivel 1.

La relación entre ambos escenarios sería la siguiente:

```text
Dado paso 1 nivel 0
  Dado paso 1 nivel 1
  Y paso 2 nivel 1

Cuando paso 2 nivel 0
  Cuando paso 3 nivel 1

Entonces paso 3 nivel 0
  Entonces paso 4 nivel 1
  Y paso 5 nivel 1
```

#### Otro ejemplo

Supongamos ahora los siguientes escenarios de nivel 0 y nivel 1:

```gherkin
@ID-ejemplo-02
Escenario: Ejemplo de escenario en dos niveles
  Dado paso 1 nivel 0
  Cuando paso 2 nivel 0
  Entonces paso 3 nivel 0
  Y paso 4 nivel 0
```

```gherkin
@ID-ejemplo-02
# redefinition.stepMap: 2-1-1-1
Escenario: Ejemplo de escenario en dos niveles
  Dado paso 1 nivel 1
  Y paso 2 nivel 1
  Cuando paso 3 nivel 1
  Entonces paso 4 nivel 1
  Y paso 5 nivel 1
```

Como el escenario de nivel 0 tiene 4 pasos, [`redefinition.stepMap`](#redefinitionstepmap) debe tener también 4
elementos.

La relación entre los pasos sería esta:

```text
Dado paso 1 nivel 0
  Dado paso 1 nivel 1
  Y paso 2 nivel 1

Cuando paso 2 nivel 0
  Cuando paso 3 nivel 1

Entonces paso 3 nivel 0
  Entonces paso 4 nivel 1

Y paso 4 nivel 0
  Y paso 5 nivel 1
```

#### Reglas de mapeo (`stepMap`)

* El bloque **Antecedentes** de una característica de **nivel 0 (definición)** se ignora durante la redefinition.
* Los pasos definidos en el bloque **Antecedentes** NO deben tenerse en cuenta al construir `stepMap`.
* Si defines `stepMap`, el número de elementos debe coincidir con el número total de pasos del escenario de nivel 0,
  sin incluir pasos de **Antecedentes**.
* Si defines `stepMap`, la suma de todos sus valores debe coincidir con el número total de pasos del escenario de nivel 1.
* La relación entre pasos es **1..n**, por lo que los valores de `stepMap` deben ser siempre mayores que 0.
* La palabra reservada al inicio de cada paso (`Dado`, `Cuando`, `Entonces`, `Y`, etc.) no afecta al funcionamiento ni a
  la relación entre pasos en Wakamiti.





[jsonpath]: https://goessner.net/articles/JsonPath/
[xpath]: https://en.wikipedia.org/wiki/XPath (XPath)
[gpath]: https://accenture.github.io/bdd-for-all/GPATH.html (GPath)
