# Publicación y consumo

Mandarina se puede consumir desde otro repositorio de dos formas:

1. **Composite build** (`includeBuild`): el consumidor compila contra el código
   del motor y ve los cambios al instante. Es lo recomendado durante el
   desarrollo del juego.
2. **Maven local** (`publishToMavenLocal`): el consumidor depende de
   coordenadas `mandarina:<módulo>:0.1.1`. Es lo recomendado para builds
   reproducibles o para probar el empaquetado.

Los módulos publicables son `engine`, `processor`, `render` y `collision`.
`demo` es una aplicación y no se publica.

## 1. Qué genera la publicación

```bash
./gradlew publishToMavenLocal
```

Cada módulo produce:

- JAR principal;
- JAR de fuentes (`-sources.jar`);
- JAR de Javadoc (`-javadoc.jar`);
- POM y metadatos de Gradle.

Coordenadas:

```text
mandarina:engine:0.1.1
mandarina:processor:0.1.1
mandarina:render:0.1.1
mandarina:collision:0.1.1
```

`render` publica sus dependencias de LWJGL y los nativos de Linux y Windows.
`collision` y `render` declaran `engine` como dependencia transitiva.

## 2. Consumidor con composite build

En el repositorio del juego:

```groovy
// settings.gradle
rootProject.name = 'doomlike'
includeBuild('../mandarina')
```

```groovy
// build.gradle
plugins {
    id 'application'
}

repositories {
    mavenCentral()
}

dependencies {
    implementation 'mandarina:engine:0.1.1'
    implementation 'mandarina:render:0.1.1'
    implementation 'mandarina:collision:0.1.1'

    annotationProcessor 'mandarina:processor:0.1.1'
}

application {
    mainClass = 'doomlike.Main'
}
```

Gradle sustituye esas coordenadas por los proyectos incluidos porque el grupo y
la versión coinciden (`mandarina`, `0.1.1`). No hace falta publicar nada.

Si el consumidor está al lado del motor:

```text
POO/
  mandarina/
  doomlike/
```

`includeBuild('../mandarina')` es suficiente. Con otra distribución de carpetas,
ajusta la ruta relativa.

### Procesador de anotaciones

El registro de módulos se genera en compilación. Sin esta línea, el consumidor
puede usar el motor pero no tendrá `MandarinaRegistry`:

```groovy
annotationProcessor 'mandarina:processor:0.1.1'
```

Y el paquete del registro se elige con:

```groovy
tasks.withType(JavaCompile).configureEach {
    options.compilerArgs += ['-Amandarina.registryPackage=doomlike.registry']
}
```

## 3. Consumidor con Maven local

Primero, en el repositorio del motor:

```bash
./gradlew publishToMavenLocal
```

Después, en el consumidor:

```groovy
repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation 'mandarina:engine:0.1.1'
    implementation 'mandarina:render:0.1.1'
    implementation 'mandarina:collision:0.1.1'
    annotationProcessor 'mandarina:processor:0.1.1'
}
```

Los artefactos quedan en `~/.m2/repository/mandarina/`. Cada cambio del motor
requiere volver a ejecutar `publishToMavenLocal`; el consumidor no ve el código
fuente.

## 4. Composite build frente a Maven local

| Criterio | Composite build | Maven local |
|---|---|---|
| Ve cambios al instante | Sí | No, hay que republicar |
| Reproduce el JAR/POM final | No exactamente | Sí |
| Configuración inicial | `includeBuild` | `publishToMavenLocal` + `mavenLocal()` |
| Recomendado para | Desarrollo del juego | Verificar empaquetado, CI |

No uses las dos a la vez para los mismos módulos: Gradle puede resolver una
mezcla de proyectos incluidos y artefactos. Elige una por build.

## 5. Versionado

La versión vive en `build.gradle`:

```groovy
allprojects {
    group = 'mandarina'
    version = '0.1.1'
}
```

Si cambias la versión, actualiza también las coordenadas del consumidor y
vuelve a publicar. Para el proyecto del curso, una versión fija por entrega es
suficiente; no hace falta un repositorio remoto.

## 6. Comprobar la publicación

```bash
./gradlew publishToMavenLocal
find ~/.m2/repository/mandarina -maxdepth 2 -type d
```

Debe aparecer una carpeta por módulo con la versión `0.1.1`. El POM de `render`
incluye `engine` y LWJGL; el de `collision` incluye `engine`.

## 7. Límites actuales

- No hay publicación a Maven Central ni a un repositorio remoto configurado.
- No se firman artefactos.
- No hay versionado automático por commit.
- El consumidor sigue necesitando Java 21 (el build propio del consumidor puede
  usar su propio toolchain).

Para el repositorio del juego, la ruta más simple es composite build durante el
desarrollo y `publishToMavenLocal` cuando quieras comprobar que el POM y los JAR
alcanzan.
