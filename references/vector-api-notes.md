# Vector API Notes

## Current Vector Behavior

The known tested Vector build is `2.0 (3043)`. Its loader chooses the modern path only when `targetApiVersion >= 101`.

Observed loader strategy:

```text
targetApi >= 101 -> MODERN, read META-INF/xposed/java_init.list
has assets/xposed_init -> LEGACY
targetApi == 100 -> UNSUPPORTED
```

This means a module intended for this current Vector build should use:

```properties
minApiVersion=101
targetApiVersion=101
staticScope=false
```

## Modern Entry Shape

Modern entry classes should extend:

```java
io.github.libxposed.api.XposedModule
```

For the current Vector source, the framework instantiates entries using a no-arg constructor:

```kotlin
val constructor = moduleClass.getDeclaredConstructor()
val moduleInstance = constructor.newInstance() as XposedModule
moduleInstance.attachFramework(vectorContext)
moduleInstance.onModuleLoaded(...)
```

Do not use old draft constructors such as:

```java
public Entry(XposedInterface base, ModuleLoadedParam param)
```

## Hook Pattern

Use the interceptor-chain API:

```java
hook(method)
    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
    .intercept(chain -> {
        Object result = chain.proceed();
        // post logic
        return result;
    });
```

For a startup Toast proof, hook `Application.attach(Context)`, call `chain.proceed()` first, then use the attached `Context`.

For target-app business hooks, also wait until after `Application.attach(Context)` completes and resolve target classes through the attached context's class loader:

```java
Object result = chain.proceed();
Context context = (Context) chain.getArg(0);
ClassLoader appLoader = context.getClassLoader();
Class<?> targetClass = appLoader.loadClass("com.example.TargetClass");
```

Avoid resolving target app classes directly in `onPackageLoaded`; that can use the wrong class loader or run before the app has initialized its real loader.

## Packaging Checks

Final APK must contain:

```text
META-INF/xposed/module.prop
META-INF/xposed/java_init.list
```

It may contain `assets/xposed_init` as fallback, but current Vector should load the modern entry first when `targetApiVersion=101`.

Final APK must not contain:

```text
io/github/libxposed/**
```

Use `compileOnly` for stubs.

## Building Without Global Gradle

Assume global `gradle` may be missing. Use project wrapper first:

```bash
./gradlew :app:assembleDebug
```

If a copied template has no wrapper, either:

```bash
GRADLEW=/path/to/known/gradlew ./build_debug.sh
```

The distributable template includes Gradle wrapper `8.7`. If no wrapper exists in a derived project, tell the user to add a Gradle wrapper, set `GRADLEW=/path/to/gradlew`, or build from Android Studio. Avoid making global Gradle installation a hard prerequisite.

## Java 17 Requirement

Android Gradle Plugin 8.x requires JDK 17. If `java` is missing or points to Java 8/11/21+, do not continue blindly.

Preferred handling:

```bash
export JDK_HOME=/path/to/jdk17
export JAVA_HOME="$JDK_HOME"
./gradlew -Dorg.gradle.java.home="$JDK_HOME" :app:assembleDebug
```

On macOS, try `/usr/libexec/java_home -v 17`, then Homebrew JDK paths such as `/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home` and `/usr/local/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`. If no JDK 17 exists, tell the user to install/provide JDK 17 or build from Android Studio configured with JDK 17.

## Android SDK Requirement

Android builds require an SDK path. Do not assume AGP can discover it.

Detection order:

```text
ANDROID_HOME
ANDROID_SDK_ROOT
local.properties sdk.dir
$HOME/Library/Android/sdk
$HOME/Android/Sdk
$HOME/Android/sdk
```

Valid SDK directories should contain:

```text
platforms/
build-tools/
```

When found, write:

```properties
sdk.dir=/path/to/android-sdk
```

If not found, tell the user to install Android SDK or set `ANDROID_HOME`/`ANDROID_SDK_ROOT`/`local.properties`. Do not continue into Gradle because the error will be less actionable.

## Distribution Hygiene

For a template meant to be shared:

```text
Do not include local.properties.
Do not hardcode user-specific absolute paths.
Include Gradle wrapper files if possible.
Keep build outputs out of the skill/template.
```

Useful checks:

```bash
rg -n '/Users/|C:\\\\Users|local.properties|build/outputs|\\.gradle' .
./preflight.sh
./build_debug.sh
```

## CLI

Use Vector CLI rather than editing SQLite directly:

```bash
adb shell su -c "/data/adb/lspd/cli status --json"
adb shell su -c "/data/adb/lspd/cli modules ls --json"
adb shell su -c "/data/adb/lspd/cli modules enable <module.pkg>"
adb shell su -c "/data/adb/lspd/cli modules disable <module.pkg>"
adb shell su -c "/data/adb/lspd/cli scope ls <module.pkg> --json"
adb shell su -c "/data/adb/lspd/cli scope add <module.pkg> <target.pkg>/0"
adb shell su -c "/data/adb/lspd/cli scope set <module.pkg> <target.pkg>/0"
adb shell su -c "/data/adb/lspd/cli scope rm <module.pkg> <target.pkg>/0"
adb shell su -c "/data/adb/lspd/cli log cat"
adb shell su -c "/data/adb/lspd/cli log clear"
```

`scope add` appends. `scope set` overwrites all scopes for the module.

## Version Gate for Automation

The known-good Vector version code for CLI module/scope automation is `3043`.

Before mutating module state or scope, run:

```bash
adb shell su -c "/data/adb/lspd/cli status --json"
```

Parse `Version Code`. Only run `modules enable`, `modules disable`, `scope add`, `scope set`, or `scope rm` when:

```text
Version Code >= 3043
```

If the CLI is unavailable or the version code is older, do not fall back to SQLite writes. Tell the user:

```text
当前手机上的 Vector 版本低于自动化要求，APK 可以安装，但请你在 Vector/LSPosed Manager 里手动启用模块并修改作用域。
```
