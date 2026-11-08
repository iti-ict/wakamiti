

Un generador de informes en formato `HTML` con los resultados de las pruebas.

## Instalación


Incluye el módulo en la sección correspondiente.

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


## Filtros del visor

El campo de búsqueda del visor admite varios filtros en forma de etiquetas. Escribe un texto y pulsa `Intro` o `,` para añadirlo. Todos los filtros positivos deben coincidir en el contenido del escenario (incluidos los tags); un filtro que empiece por `!` excluye las coincidencias. Selecciona una etiqueta y pulsa `Supr` o `Retroceso` para eliminarla.

## Configuración


###  `htmlReport.output`
- Tipo: `file`
- Por defecto: `wakamiti.html`

La ruta (relativa) y el nombre del archivo generado.

Ejemplo:
```yaml
htmlReport:
  output: my-cucumber-report.json
```


###  `htmlReport.title`
- Tipo: `string`

Establece el título indicado en el informe.

Ejemplo:
```yaml
htmlReport:
  title: "Wakamiti v11"
```


### `htmlReport.extra_info.<clave>`
- Tipo: `property[]`

Añade información adicional a la cabecera del informe. Se pueden definir tantas parejas de clave y valor como se
necesiten.

Ejemplo:
```yaml
htmlReport:
  extra_info:
    entorno: preproducción
    versión: 3.0.0
```


###  `htmlReport.css`
- Tipo: `file`

Indica la ruta de un fichero css que establecerá el aspecto del informe html.

Ejemplo:
```yaml
htmlReport:
  css: Wakamiti.css
```
