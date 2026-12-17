![Maven Central](https://img.shields.io/maven-central/v/top.nontage/jvm-context?label=Maven%20Central)
![License](https://img.shields.io/github/license/seanmud0319/jvmcontext)
![CI](https://github.com/SeanMud0319/JvmContext/actions/workflows/ci.yml/badge.svg)
# JvmContext

A lightweight utility that provides access to the JVM's `Instrumentation` instance without manual agent configuration.


## Java Version Supported

| Version | Windows | Linux | macOS |
|:--------|:-------:|:-----:|:-----:|
| Java 8  |   ✅    |  ✅   |  ➖   |
| Java 11 |   ✅    |  ✅   |  ✅   |
| Java 17 |   ✅    |  ✅   |  ✅   |
| Java 21 |   ✅    |  ✅   |  ✅   |
| Java 22 |   ✅    |  ✅   |  ✅   |
| Java 25 |   ✅    |  ✅   |  ✅   |

All combinations are tested by CI. ➖: there is no Temurin Java 8 build for Apple Silicon, so Java 8 is not
tested on macOS.

## Platforms Supported

| Platform | Requirements | Since |
|:---------|:---------------|:-----:|
| Windows x86-64 | no Visual C++ runtime needed | 1.0.0 |
| Linux x86-64 | glibc 2.28+ (Ubuntu 18.10+, Debian 10+, RHEL/Rocky 8+), no libstdc++ needed | 1.0.0 |
| macOS arm64 (Apple Silicon) | macOS 11 Big Sur+ | 1.1.0 |

Other platforms (Intel Macs, Linux arm64, musl/Alpine, ...) throw an `UnsupportedOperationException` that
names the platform.

Since 1.1.1 the native libraries are built by CI in a fixed environment (`.github/workflows/natives.yml`)
and tested on every platform above, plus Ubuntu 22.04 and Rocky Linux 8. Up to 1.1.0 the Linux library
needed glibc 2.34 and the macOS library macOS 26.

The native code finds the JVM's `instrument` library next to the running JVM first and falls back to
`JAVA_HOME`, so it also works when `JAVA_HOME` points at a different JDK (also tested by CI).


## Installation

### Maven

Add the following dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>top.nontage</groupId>
    <artifactId>jvm-context</artifactId>
    <version>1.1.1</version>
</dependency>
```

### Gradle

Add the following dependency to your `build.gradle`:

```gradle
dependencies {
    implementation 'top.nontage:jvm-context:1.1.1'
}
```

### Build from Source

To build the project locally:

```bash
git clone https://github.com/SeanMud0319/JvmContext.git
cd JvmContext
mvn clean install
```


## Quick Start

```java
Instrumentation inst = JvmContext.getInstrumentation();
```


## How It Works

`JvmContext` obtains the `Instrumentation` instance by using native JVMTI to dynamically attach an agent to the running JVM.

1. Native code locates the JVM's internal `instrument` library (`instrument.dll` / `libinstrument.so` / `libinstrument.dylib`)
2. Calls `Agent_OnAttach` to load a temporary agent JAR
3. The agent stores the `Instrumentation` instance in a system property
4. `JvmContext` retrieves and returns it


## Example

```java
import top.nontage.jvmcontext.JvmContext;
import java.lang.instrument.Instrumentation;

public class Example {
    public static void main(String[] args) {
        Instrumentation inst = JvmContext.getInstrumentation();
        
        System.out.println("Loaded classes: " + inst.getAllLoadedClasses().length);
        System.out.println("Object size: " + inst.getObjectSize(new Object()));
    }
}
```


## Requirements

- Java 8 or higher (on macOS, Java 8 is untested)
- Windows x86-64, Linux x86-64 or macOS arm64; see [Platforms Supported](#platforms-supported)


## License

Apache License 2.0
