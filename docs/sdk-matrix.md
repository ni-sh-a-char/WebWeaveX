# WebWeaveX — Cross-Language SDK Selection Guide

WebWeaveX implements the canonical runtime pipeline, Kaalka v5 (`webweavex-formula+kaalka@5.0.0`), and PBKDF2-HMAC-SHA256 + AES-256-GCM (`kaalka+aes-256-gcm`) natively per language without subprocess bridges.

---

## Verified SDK Availability Matrix

| SDK Language | Distribution | Installation / Coordinates | Latest Version | Ecosystem Branch | Primary Surfaces |
|:---|:---|:---|:---|:---|:---|
| **Python** | PyPI | `pip install webweavex` | `v3.1.0` | [`python`](https://github.com/ni-sh-a-char/WebWeaveX/tree/python) | Web, Native, Repo, Connectors |
| **JavaScript / TypeScript** | npm | `npm install webweavex` | `v3.1.0` | [`javascript`](https://github.com/ni-sh-a-char/WebWeaveX/tree/javascript) | Web, Browser AI, Node.js |
| **Dart / Flutter** | pub.dev | `dart pub add webweavex` | `v3.1.0` | [`dart`](https://github.com/ni-sh-a-char/WebWeaveX/tree/dart) | Web, Flutter, Mobile |
| **Java** | Maven Central | `io.github.piyush-mishra-00:webweavex:3.1.0` | `v3.1.0` | [`java`](https://github.com/ni-sh-a-char/WebWeaveX/tree/java) | Enterprise Web, JVM Services |
| **Kotlin** | GitHub Self-Contained JAR | `implementation(files("webweavex-kotlin-3.1.0.jar"))` (`io.github.piyush-mishra-00:webweavex-kotlin:3.1.0` for Gradle/Maven) | `v3.1.0` | [`kotlin`](https://github.com/ni-sh-a-char/WebWeaveX/tree/kotlin) | Android, KMP, JVM |

---

## Parity Guarantee

All 5 SDKs pass 5-way byte-exact parity for canonical JSON serialization, SHA-256 deterministic hashing, Kaalka v5 transform (`webweavex-formula+kaalka@5.0.0`), and PBKDF2-HMAC-SHA256 (100,000 iterations) + AES-256-GCM authenticated session envelopes (`kaalka-gcm-v1:`).
