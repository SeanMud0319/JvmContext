![Maven Central](https://img.shields.io/maven-central/v/top.nontage/jvm-context?label=Maven%20Central)
![License](https://img.shields.io/github/license/seanmud0319/jvmcontext)
![CI](https://github.com/SeanMud0319/JvmContext/actions/workflows/ci.yml/badge.svg)
# JvmContext

A lightweight utility that provides access to the JVM's `Instrumentation` instance without manual agent configuration.


## Java Version Supported

| Version | Status |
|:--------|:------:|
| Java 8  |   ✅    |
| Java 11 |   ✅    |
| Java 17 |   ✅    |
| Java 21 |   ✅    |
| Java 22 |   ✅    |
| Java 25 |   ✅    |

## Platforms Supported

| Platform | Native library |
|:---------|:--------------:|
| Windows x86-64 | ✅ |
| Linux x86-64 | ✅ |
| macOS arm64 (Apple Silicon) | ✅ (since 1.1.0) |

Other platforms (Intel Macs, Linux arm64, ...) throw an `UnsupportedOperationException` that names the
platform.

Since 1.1.1 the libraries are built by CI (`.github/workflows/natives.yml`): the Linux library needs glibc
2.28 or newer and no libstdc++, the macOS library macOS 11 or newer, the Windows library no Visual C++
runtime.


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

1. Native code locates the JVM's internal `instrument` library (`instrument.dll` / `libinstrument.so`)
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

- Java 8 or higher
- Windows / Linux (x86-64)
- How about macOS? (I don't have Mac, so I can't compile for Mac)


## License

Apache License 2.0
