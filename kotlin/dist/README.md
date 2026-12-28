# WebWeaveX Kotlin SDK v3.1.0

## Quick Start

### 1. Add the JAR to your project

**Gradle (local self-contained JAR — includes `kotlin-stdlib`):**
```kotlin
dependencies {
    implementation(files("dist/webweavex-kotlin-3.1.0.jar"))
}
```

**Gradle (Maven coordinates after publishing):**
```kotlin
dependencies {
    implementation("io.github.piyush-mishra-00:webweavex-kotlin:3.1.0")
}
```

**Maven:**
```xml
<dependency>
    <groupId>io.github.piyush-mishra-00</groupId>
    <artifactId>webweavex-kotlin</artifactId>
    <version>3.1.0</version>
</dependency>
```

### 2. Usage

```kotlin
import io.webweavex.WebWeaveX

fun main() {
    // Extract runtime cognition from a URL or raw HTML/JSON/Markdown
    val result = WebWeaveX.extract("https://example.com")

    // Access the deterministic pipeline hash (64-char SHA-256)
    println("Hash: ${result.fingerprint}")

    // Access runtime graph nodes
    println("Nodes: ${result.nodes}")
}
```

## What is WebWeaveX?

Deterministic runtime cognition infrastructure for humans and AI agents.
Same Kaalka v5 (`webweavex-formula+kaalka@5.0.0`) + PBKDF2-HMAC-SHA256 / AES-256-GCM
(`kaalka+aes-256-gcm`) authenticated encryption, replay equivalence, and
cross-language parity as the Python, JavaScript, Dart, and Java SDKs.

## License

Apache 2.0
