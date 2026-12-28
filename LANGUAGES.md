# WebWeaveX Language Implementations

WebWeaveX is **deterministic runtime cognition infrastructure for humans and AI agents**, implemented **natively per language** on isolated ecosystem branches.

| Branch | Ecosystem Purpose | Package / Coordinate | Version Status | Supported Surfaces |
|:---|:---|:---|:---|:---|
| [`main`](https://github.com/ni-sh-a-char/WebWeaveX) | Language-neutral architecture & ecosystem portal | — | Active Portal | Ecosystem Specification |
| [`python`](https://github.com/ni-sh-a-char/WebWeaveX/tree/python) | Production-grade Python runtime | [PyPI `webweavex`](https://pypi.org/project/webweavex/) | **Stable (v3.0.1)** | Web, Native, Repo, Connectors |
| [`javascript`](https://github.com/ni-sh-a-char/WebWeaveX/tree/javascript) | Production-grade Node/TypeScript runtime | [npm `webweavex`](https://www.npmjs.com/package/webweavex) | **Stable (v3.0.0)** | Web, Node.js, Browser AI |
| [`dart`](https://github.com/ni-sh-a-char/WebWeaveX/tree/dart) | Production-grade Flutter/Dart runtime | [pub.dev `webweavex`](https://pub.dev/packages/webweavex) | **Stable (v3.0.0)** | Web, Flutter, Mobile |
| [`java`](https://github.com/ni-sh-a-char/WebWeaveX/tree/java) | Production-grade Enterprise Java runtime | [Maven Central `io.github.piyush-mishra-00:webweavex`](https://central.sonatype.com/artifact/io.github.piyush-mishra-00/webweavex) | **Stable (v3.0.0)** | Enterprise JVM, Web, Connectors |
| [`kotlin`](https://github.com/ni-sh-a-char/WebWeaveX/tree/kotlin) | Production-grade Native Kotlin runtime | [Prebuilt fat JAR (`webweavex-kotlin-3.0.0.jar`)](https://github.com/ni-sh-a-char/WebWeaveX/tree/kotlin/kotlin/dist) | **Stable (v3.0.0)** | Android, KMP, JVM |
| `rust` | Performance extraction workers (planned) | `webweavex-rs` | Planned | Rust Worker Engines |
| `go` | Sidecar deployment agents (planned) | `webweavex-go` | Planned | Go Deployment Sidecars |

## Choosing an implementation

| Primary Use Case | Recommended Branch | Installation |
|:---|:---|:---|
| PyPI services, AI Notebooks, Data Science, Enterprise Python | [`python`](https://github.com/ni-sh-a-char/WebWeaveX/tree/python) | `pip install webweavex` |
| Node.js, Playwright, Browser AI agents, npm/ESM/CJS | [`javascript`](https://github.com/ni-sh-a-char/WebWeaveX/tree/javascript) | `npm install webweavex` |
| Flutter apps, Cross-Platform Mobile agents, Dart backend | [`dart`](https://github.com/ni-sh-a-char/WebWeaveX/tree/dart) | `dart pub add webweavex` |
| Spring Boot microservices, Enterprise JVM automation | [`java`](https://github.com/ni-sh-a-char/WebWeaveX/tree/java) | `io.github.piyush-mishra-00:webweavex:3.0.0` |
| Native Android AI agents, Kotlin Multiplatform (KMP) | [`kotlin`](https://github.com/ni-sh-a-char/WebWeaveX/tree/kotlin) | `implementation(files("webweavex-kotlin-3.0.0.jar"))` |
| Architecture, security, parity specs, ecosystem vision | [`main`](https://github.com/ni-sh-a-char/WebWeaveX) | GitHub Ecosystem Portal |

## Shared Pillars Across All Implementations

1. Universal Runtime Cognition  
2. Deterministic Serialization & Normalization  
3. Replay Equivalence & Graph Matching  
4. Bounded Reconstruction  
5. Federated Memory Fabric  
6. Allowlisted Execution Sandbox  
7. Authenticated Continuation (Authorized Sessions Only)  
8. Cross-Language Parity (Kaalka v5 + PBKDF2-HMAC-SHA256 + AES-256-GCM)  
9. Stable Graph Identity & SHA-256 Hashes  
