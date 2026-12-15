# Wakamiti

[Wakamiti](https://github.com/iti-ict/wakamiti) is a BDD-style, black-box testing framework. Test plans are written
in Gherkin and executed by an engine whose steps, data types and reporters come from pluggable modules.

This image bundles the Wakamiti launcher on top of a Java 17 runtime (Eclipse Temurin, Alpine). It is published for
`linux/amd64` and `linux/arm64`.

## Tags

* `latest`: the most recent release.
* `<version>` (e.g. `3.2.1`): a specific release.

## Quick start

Create a `wakamiti.yaml` and your `.feature` files in a folder, then run Wakamiti from it by mounting the folder as
`/wakamiti`:

* Linux / macOS:
```shell
docker run --rm -it -v "$(pwd):/wakamiti" wakamiti/wakamiti
```

* Windows (cmd):
```shell
docker run --rm -it -v "%cd%:/wakamiti" wakamiti/wakamiti
```

A minimal `wakamiti.yaml`:

```yaml
wakamiti:
  resourceTypes:
    - gherkin
  launcher:
    modules:
      - es.iti.wakamiti:rest-wakamiti-plugin:3.0.0
```

The modules listed in `launcher.modules` are downloaded on first run. Generated files (results, reports) are written
to the mounted folder and are owned by your host user.

## Usage notes

* **Arguments**: everything after the image name is passed to the Wakamiti launcher, e.g.
  `docker run --rm -v "$(pwd):/wakamiti" wakamiti/wakamiti --debug`.
* **Module cache**: downloaded modules are stored in `/repository`. Mount a volume there to avoid downloading them on
  every run: `-v wakamiti-repository:/repository`.
* **Timezone**: defaults to `Europe/Madrid`; override it with `-e TZ=<zone>`.
* **Extra classpath**: use `-e ADD_CLASSPATH=<path>` to add folders or JARs (e.g. custom steps) to the classpath.
* **Tests against `localhost`**: from inside the container, `localhost` is the container itself. Use
  `host.docker.internal` to reach services running on the host. On Linux, add
  `--add-host=host.docker.internal:host-gateway` to the `docker run` command to make it resolvable.

### Use an X11 server

Only needed for plugins that open a graphical interface (e.g. a browser).

* Windows (WSL):
```shell
docker run --rm -it -e DISPLAY=$DISPLAY -v "$(pwd):/wakamiti" -v /tmp/.X11-unix:/tmp/.X11-unix -v /mnt/wslg:/mnt/wslg wakamiti/wakamiti
```

* Linux:
```shell
docker run --rm -it -e DISPLAY=$DISPLAY -v "$(pwd):/wakamiti" -v /tmp/.X11-unix:/tmp/.X11-unix wakamiti/wakamiti
```

## More information

* Documentation: https://iti-ict.github.io/wakamiti/
* Source code and issues: https://github.com/iti-ict/wakamiti
