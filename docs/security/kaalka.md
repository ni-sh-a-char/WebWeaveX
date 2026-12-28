# Kaalka Cryptographic Persistence (`kaalka v5` + `AES-256-GCM`)

Kaalka is the deterministic cryptographic layer for persisted WebWeaveX runtime state across all five SDKs (Python, JavaScript, Dart, Java, Kotlin).

## Layering Specification

1. **Deterministic Canonicalization:** Input values are normalized with `normalize_runtime_value` / `stable_serialize`.
2. **Kaalka v5 Inner Transform (`webweavex-formula+kaalka@5.0.0`):** Deterministic time-key derivation (`derive_kaalka_time_key`) and byte-offset cipher producing byte-identical Base64 inner ciphertext.
3. **PBKDF2-HMAC-SHA256 Key Derivation:** 100,000 iterations over `SHA-256("webweavex-kaalka-aes256gcm-v1:" + normalizedKey)[:16]`.
4. **AES-256-GCM Authenticated Envelope (`kaalka-gcm-v1:`):** Deterministic synthetic 96-bit nonce (`HMAC-SHA256(aes_key, inner_b64)[:12]`) + AES-256-GCM with AAD `webweavex-kaalka-v5+aes-256-gcm`.

## Python Example

```python
from core.crypto.kaalka_runtime_engine import encrypt_value, decrypt_value
from core.crypto.kaalka_aes_gcm import seal_kaalka_aes_gcm, unseal_kaalka_aes_gcm

# Deterministic Kaalka v5 field transform
enc = encrypt_value({"role": "agent"}, "session-key")
dec = decrypt_value(enc["encrypted"], "session-key")

# Authenticated AES-256-GCM envelope over Kaalka v5
token = seal_kaalka_aes_gcm("session-payload", "session-key")
plaintext = unseal_kaalka_aes_gcm(token, "session-key")
```
