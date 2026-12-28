# WebWeaveX — Performance Benchmarks & 5-SDK Determinism Report

This document reports empirical performance metrics measured across all five production SDK worktrees (Windows x64, Python 3.14, Node.js v22, Dart 3, Temurin JDK 21, Kotlin 1.9).

---

## Measured Cross-Language Benchmark Matrix

| Metric | Python (`v3.1.1`) | JavaScript Node (`v3.1.1`) | Dart 3 (`v3.1.1`) | Java 21 (`v3.1.1`) | Kotlin 1.9 (`v3.1.1`) |
|:---|:---|:---|:---|:---|:---|
| **Deterministic SHA-256 Hash Rate** | 57,993 ops/sec | 140,232 ops/sec | 63,694 ops/sec | 28,519 ops/sec | 20,441 ops/sec |
| **Kaalka v5 Encrypt + Decrypt (10 KB)** | 3.726 ms | 0.302 ms | 3.840 ms | 0.925 ms | 0.659 ms |
| **Kaalka + PBKDF2-HMAC-SHA256 + AES-256-GCM (10 KB)** | 118.082 ms | 86.063 ms | 884.982 ms | 200.955 ms | 183.079 ms |

> *Note:* Kaalka + AES-256-GCM derives a 256-bit key via 100,000-iteration PBKDF2-HMAC-SHA256 on each call (pure Dart PBKDF2 accounts for its higher KDF time vs native OpenSSL/JCA in Python, Node, Java, and Kotlin). Production callers can cache derived keys per session key for sub-millisecond AES-256-GCM throughput.

---

## 5-SDK Cryptographic & Canonical Parity Verification

Tested across Python, JavaScript, Dart, Java, and Kotlin with `{"b": 2, "a": 1, "float_val": 0.1 + 0.2, "text": "hello 🚀"}` and session key `"secret-session-key"`:

- **Canonical JSON:** `{"a":1,"b":2,"float_val":0.30000000000000004,"text":"hello 🚀"}` — **5/5 identical**
- **SHA-256 Digest:** `66b3a03533924d1444e75a3f90dc9f04777baa01bbe459326653831f72cd1044` — **5/5 identical**
- **Kaalka v5 Ciphertext:** `XgZGCCEZFQxNDicgGxJXXmJVaVVtWWUcNSwrMS8wMTIzNDU2Nzg5Ojs8PUI7MoV3i4g3UDmAfoaHiz0OvrqhRKA=` — **5/5 identical**
- **Kaalka + AES-256-GCM Envelope (`kaalka-gcm-v1:`):** 100,000-iter PBKDF2-HMAC-SHA256 + synthetic HMAC-SHA256 nonce + AES-256-GCM with AAD `webweavex-kaalka-v5+aes-256-gcm` — **5/5 byte-for-byte identical & mutually decryptable**
