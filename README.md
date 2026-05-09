# Connect Four

A Connect Four game built with **Kotlin/JS** and **Compose HTML**, running entirely in the browser.

## Features

- Configurable board size and win length
- Animated piece drops
- Game state persistence via `localStorage`
- Two-player local mode

## Run

```bash
./gradlew jsBrowserDevelopmentRun
```

Then open [http://localhost:8080](http://localhost:8080) in your browser.

## Test

```bash
./gradlew jsTest
```

## Production build

```bash
./gradlew jsBrowserProductionWebpack
```

Output is placed in `build/dist/`.

## Tech stack

- [Kotlin/JS](https://kotlinlang.org/docs/js-overview.html)
- [Compose Multiplatform HTML](https://github.com/JetBrains/compose-multiplatform)
- Gradle with Kotlin DSL
