# AutoShot

AutoShot provides a set of tools to automate the generation and execution of screenshot tests for Android Compose applications using AGP's native Compose Screenshot Test Suites (`android.testOptions.screenshotTests`):
1. A compiler-agnostic **CLI Processor** that generates top-level `@PreviewTest` wrappers from Composable previews.
2. A **KSP Processor** that runs during compilation to discover annotations and output metadata.
3. A **Gradle Plugin** that configures AGP's screenshot test suite and wires up wrapper generation and copy tasks seamlessly.

---

## Dual-Mode Architecture

AutoShot supports two modes of execution for generating test files:

### 1. KSP Mode (Default, compiler-integrated)
* **How it works**: KSP scans code for `@Preview` annotations during compilation and outputs a lightweight metadata file (`autoshot_metadata.txt`). The `generate<VariantName>ScreenshotWrappers` task then reads this metadata to generate the final screenshot test files.
* **Benefit**: 100% accurate symbol resolution (including wildcard imports and custom annotations declared in external libraries).

### 2. Standalone Mode (Independent scan)
* **How it works**: Bypasses the KSP compiler plugin entirely. The `generate<VariantName>ScreenshotWrappers` task scans your raw Kotlin source code files directly using a fast built-in tokenizer/parser.
* **Benefit**: Rapid execution, zero compiler/KSP overhead, and does not require compile-time AGP dependencies.

---

## Getting Started

### 1. Publish to Maven Local
To use the tools in your project, publish the binaries locally:
```bash
make publish-all
```

### 2. Configure Plugin Repositories (`settings.gradle.kts`)
Released versions (`dev.fediim:*`) publish to **Fediim Reposilite** (`https://maven.fediim.dev/releases`, public read, no credentials required) and **Maven Central** (`mavenCentral()`). Add the public Reposilite repository to both `pluginManagement` and `dependencyResolutionManagement`:

```kotlin
pluginManagement {
    repositories {
        maven("https://maven.fediim.dev/releases") {
            content {
                includeGroup("dev.fediim")
                includeGroup("dev.fediim.plugin.autoshot")
            }
        }
        google()
        mavenCentral()
        gradlePluginPortal()
        mavenLocal() // For local development
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://maven.fediim.dev/releases") {
            content { includeGroup("dev.fediim") }
        }
        google()
        mavenCentral()
        mavenLocal() // For local development
    }
}
```

For internal `-SNAPSHOT` builds (retained for the **3 latest** versions/builds on dev Reposilite), add `http://ntcserver-macmini:8083/snapshots` over Tailscale (`isAllowInsecureProtocol = true`, or `https://reposilite.fediim.dev/snapshots` behind Cloudflare Access).

Alternatively, for `-SNAPSHOT` builds hosted on GitHub Packages (`https://maven.pkg.github.com/fediim-dev/autoshot`), supply credentials via `ORG_GRADLE_PROJECT_GitHubPackagesUsername` and `ORG_GRADLE_PROJECT_GitHubPackagesPassword` (`read:packages` scope):

```kotlin
maven {
    name = "GitHubPackages"
    url = uri("https://maven.pkg.github.com/fediim-dev/autoshot")
    credentials(PasswordCredentials::class)
}
```

### 3. Enable Experimental Screenshot Test Suites (`gradle.properties`)
Add both Android Screenshot Test Suite flags (AGP 9.5+ integrates screenshot testing via native test suites; the standalone `com.android.compose.screenshot` plugin is no longer required):
```properties
android.experimental.enableScreenshotTest=true
android.experimental.testSuiteSupport=true
```

### 4. Configure Version Catalog (`libs.versions.toml`)
Configure AGP 9.5+, the screenshot validation API/engine version, and the AutoShot plugin:
```toml
[versions]
agp = "9.5.3"
screenshot = "0.0.1-alpha18"
screenshot-validation-api = "0.0.1-alpha18"

[libraries]
screenshot-validation-api = { group = "com.android.tools.screenshot", name = "screenshot-validation-api", version.ref = "screenshot-validation-api" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
android-library = { id = "com.android.library", version.ref = "agp" }
fediim-autoshot = { id = "dev.fediim.plugin.autoshot", version = "1.0.0-alpha02" }
```

### 5. Apply the Plugin

**Module-level `build.gradle.kts`** (no root `com.android.compose.screenshot` plugin needed):
```kotlin
plugins {
    alias(libs.plugins.android.application) // or android.library
    alias(libs.plugins.fediim.autoshot)
}

autoshot {
    // Set to false to use Standalone mode (default is true if KSP is on classpath)
    useKsp.set(true)

    // Optional: Fully qualified class names of custom preview annotations to scan for
    customAnnotations.set(listOf("com.example.feature.MyCustomPreview"))

    // Optional AGP test suite overrides:
    // suiteName.set("screenshotTest")
    // engineVersion.set("0.0.1-alpha18")
    // targetVariants.set(listOf("debug"))
    // imageDifferenceThreshold.set(0.01f)
}
```

---

## Gradle Tasks

Regardless of which mode you choose, the plugin registers the following tasks:

### 1. Generate Test Wrappers
```bash
./gradlew generateDebugScreenshotWrappers
```
This task is always responsible for generating the Kotlin wrapper files (under `build/generated/autoshot/<variant>/kotlin`) from either the KSP metadata file (KSP mode) or by parsing sources directly (Standalone mode).

### 2. Copy to Screenshot Test Suite Source Set
```bash
./gradlew copyDebugScreenshotTests
```
Copies the generated top-level `@PreviewTest` wrappers to `src/<suiteName>/kotlin` (by default `src/screenshotTest/kotlin`) so AGP's screenshot test suite can compile and run them.

### 3. Run Validation Tests (AGP Test Suites)
```bash
# Update reference baselines (goldens into src/screenshotTestDefaultDebug/reference/)
./gradlew :<module>:updateDebugScreenshotTestDefaultTestSuite

# Validate screenshots against reference baselines (report in build/reports/tests/)
./gradlew :<module>:testDebugScreenshotTestDefaultTestSuite
```
Task naming follows AGP test suites: `update<Variant><SuiteName><Target>TestSuite` and `test<Variant><SuiteName><Target>TestSuite` (where `<SuiteName>` defaults to `ScreenshotTest` and `<Target>` is `Default`).

---

## Direct CLI Usage

If you prefer to bypass the Gradle plugin completely, you can install and use the standalone CLI runner.

### Installing the CLI

#### Via Homebrew
You can install the CLI tool using Homebrew:

```bash
brew install fediim-dev/autoshot/autoshot
```

Or tap the repository first:

```bash
brew tap fediim-dev/autoshot
brew install autoshot
```

#### Via Manual Download
Alternatively, download the standalone JAR directly from the [releases page](https://github.com/fediim-dev/autoshot/releases) and execute it using Java.

### Option A: Standalone Mode (Source Scan)

**Using Homebrew command:**
```bash
autoshot \
  --sources "src/main/kotlin,src/debug/kotlin" \
  --output "build/generated/autoshot/debug/kotlin" \
  --custom-annotations "com.example.MyCustomPreview" \
  --visibility-report "build/generated/autoshot/visibility_report.txt"
```

**Using raw JAR directly:**
```bash
java -cp autoshot-processor.jar dev.fediim.autoshot.processor.CliMain \
  --sources "src/main/kotlin,src/debug/kotlin" \
  --output "build/generated/autoshot/debug/kotlin" \
  --custom-annotations "com.example.MyCustomPreview" \
  --visibility-report "build/generated/autoshot/visibility_report.txt"
```

### Option B: Metadata Mode (KSP Metadata Parsing)

**Using Homebrew command:**
```bash
autoshot \
  --metadata "build/generated/ksp/debug/resources/autoshot_metadata.txt" \
  --output "build/generated/autoshot/debug/kotlin" \
  --visibility-report "build/generated/autoshot/visibility_report.txt"
```

**Using raw JAR directly:**
```bash
java -cp autoshot-processor.jar dev.fediim.autoshot.processor.CliMain \
  --metadata "build/generated/ksp/debug/resources/autoshot_metadata.txt" \
  --output "build/generated/autoshot/debug/kotlin" \
  --visibility-report "build/generated/autoshot/visibility_report.txt"
```

---

## Writing Composables for AutoShot

The generator searches for methods annotated with `@Preview` or any meta-annotation (like `@PreviewLightDark`).

### Requirements:
* **Visibility**: Preview functions must not be `private` so they can be referenced from the generated test wrappers.
* **Excluding Previews**: To skip generating a test for a preview, either make the preview function `private` or annotate it with `@IgnorePreview`.

```kotlin
@Composable
@PreviewLightDark
fun MyWidgetPreview() {
    MyWidget()
}

// Ignored because it has @IgnorePreview
@Composable
@Preview
@IgnorePreview
fun MyWidgetIgnoredPreview() {
    MyWidget()
}

// Ignored because it is private
@Composable
@Preview
private fun MyWidgetPrivatePreview() {
    MyWidget()
}
```

---

## Utilities

### Fix Preview Visibility
If you have private previews that you want to include in screenshot testing, run:
```bash
./gradlew updatePreviewVisibility
```
This task reads the visibility report and automatically changes the visibility of your private preview functions to `internal` in your source files.

---

## Publishing

All published artifacts share the `dev.fediim` Maven group (`fediim.dev` namespace) and `VERSION_NAME` in `gradle.properties` and `build-logic/gradle.properties`:

| Artifact | Coordinates |
|---|---|
| Annotations | `dev.fediim:autoshot-annotation:<VERSION_NAME>` |
| KSP & CLI Processor | `dev.fediim:autoshot-processor:<VERSION_NAME>` |
| Gradle Plugin | `dev.fediim:autoshot-plugin:<VERSION_NAME>` (plugin ID `dev.fediim.plugin.autoshot`) |

### Local & Reposilite Publishing
```bash
# Publish all artifacts to mavenLocal (~/.m2)
make publish-local

# Publish to Reposilite (uses REPOSILITE_URL / REPOSILITE_USERNAME / REPOSILITE_TOKEN)
make publish-reposilite
```

### CI Publishing Workflows
- **Reposilite (`.github/workflows/publish-reposilite.yml`)**: Dedicated pipeline independent of Maven Central.
  - **Prod (`https://maven.fediim.dev/releases`)**: Triggered on `v*` tags or `workflow_dispatch` (`target=prod`). Publishes non-SNAPSHOT releases only.
  - **Dev (`https://reposilite.fediim.dev/snapshots`)**: Triggered on `push` to `main` or `workflow_dispatch` (`target=dev`). Publishes `-SNAPSHOT` builds only (3-version retention on dev Reposilite).
- **Releases (`.github/workflows/publish-release.yml`)**: Triggered on `v<VERSION_NAME>` tags (or `workflow_dispatch`). Verifies formatting, tests, and POM metadata, then publishes signed releases to **Maven Central** (gated by the `maven-central` GitHub environment), mirrors to **GitHub Packages** and optionally **Reposilite**, creates the GitHub Release, and updates `Formula/autoshot.rb`.
- **Snapshots (`.github/workflows/publish-snapshot.yml`)**: Manual `workflow_dispatch` on `main` when `VERSION_NAME` ends in `-SNAPSHOT`. Publishes unsigned snapshots to **GitHub Packages** and optionally **Reposilite**.

Configure the following secrets in the `maven-central` GitHub environment (same convention as `anysdui-kmp`):
- `MAVEN_CENTRAL_USERNAME` / `MAVEN_CENTRAL_PASSWORD`
- `SIGNING_IN_MEMORY_KEY` / `SIGNING_IN_MEMORY_KEY_PASSWORD` / `SIGNING_IN_MEMORY_KEY_ID` (optional)
