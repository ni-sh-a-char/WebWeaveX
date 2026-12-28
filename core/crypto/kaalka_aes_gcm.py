"""
Kaalka v5 + PBKDF2-HMAC-SHA256 + AES-256-GCM authenticated session & envelope sealing.

Layering:
  plaintext -> Kaalka v5 deterministic transform -> PBKDF2-HMAC-SHA256 (100,000 iters)
  -> deterministic 96-bit synthetic nonce (HMAC-SHA256(aes_key, inner)[:12])
  -> AES-256-GCM(key, iv, inner, aad="webweavex-kaalka-v5+aes-256-gcm")
  -> "kaalka-gcm-v1:" + base64(iv || ciphertext || tag16)

Preserves 100% deterministic cross-language parity with JS, Dart, Java, and Kotlin,
provides genuine AES-256-GCM confidentiality and integrity authentication, and
supports backwards-compatible decryption of legacy Kaalka v5-only tokens.
"""
from __future__ import annotations

import base64
import hashlib
import hmac
from typing import Any, Dict

from cryptography.hazmat.primitives.ciphers.aead import AESGCM

from core.crypto.kaalka_runtime_engine import decrypt_value, encrypt_value
from core.determinism.normalization import normalize_runtime_value

KAALKA_AES_GCM_PREFIX = "kaalka-gcm-v1:"
KAALKA_AES_GCM_ALGORITHM = "kaalka+aes-256-gcm"
PBKDF2_ITERATIONS = 100_000
SALT_CONTEXT = b"webweavex-kaalka-aes256gcm-v1:"
AAD_BYTES = b"webweavex-kaalka-v5+aes-256-gcm"


def derive_aes_gcm_key(key: str) -> bytes:
    """Derive a 256-bit AES key using PBKDF2-HMAC-SHA256 with a deterministic salt."""
    normalized = normalize_runtime_value(key)
    salt = hashlib.sha256(SALT_CONTEXT + normalized.encode("utf-8")).digest()[:16]
    return hashlib.pbkdf2_hmac(
        "sha256",
        key.encode("utf-8"),
        salt,
        PBKDF2_ITERATIONS,
        dklen=32,
    )


def seal_kaalka_aes_gcm(plaintext: str, key: str) -> str:
    """Layer Kaalka v5 inside PBKDF2-HMAC-SHA256 + AES-256-GCM authenticated encryption."""
    inner_b64 = encrypt_value(plaintext, key)["encrypted"]
    inner_bytes = inner_b64.encode("utf-8")
    aes_key = derive_aes_gcm_key(key)
    iv = hmac.new(aes_key, inner_bytes, hashlib.sha256).digest()[:12]
    ct_and_tag = AESGCM(aes_key).encrypt(iv, inner_bytes, AAD_BYTES)
    return KAALKA_AES_GCM_PREFIX + base64.b64encode(iv + ct_and_tag).decode("ascii")


def unseal_kaalka_aes_gcm(token: str, key: str) -> str:
    """Verify AES-256-GCM authentication tag, decrypt, and unwrap Kaalka v5."""
    if not token.startswith(KAALKA_AES_GCM_PREFIX):
        # Backwards-compatible fallback for legacy Kaalka v5-only tokens.
        return str(decrypt_value(token, key)["decrypted"])
    raw = base64.b64decode(token[len(KAALKA_AES_GCM_PREFIX) :].encode("ascii"))
    if len(raw) < 12 + 16:
        raise ValueError("Invalid kaalka-gcm-v1 envelope: truncated payload")
    iv = raw[:12]
    ct_and_tag = raw[12:]
    aes_key = derive_aes_gcm_key(key)
    inner_bytes = AESGCM(aes_key).decrypt(iv, ct_and_tag, AAD_BYTES)
    inner_b64 = inner_bytes.decode("utf-8")
    return str(decrypt_value(inner_b64, key)["decrypted"])


def encrypt_aes_gcm(value: Any, key: str) -> Dict[str, Any]:
    """Authenticated deterministic encryption envelope for arbitrary canonical values."""
    from core.determinism.normalization import stable_serialize

    serialized = stable_serialize(value)
    sealed = seal_kaalka_aes_gcm(serialized, key)
    return {
        "encrypted": sealed,
        "algorithm": KAALKA_AES_GCM_ALGORITHM,
        "kdf": "PBKDF2-HMAC-SHA256",
        "cipher": "AES-256-GCM",
        "deterministic": True,
        "bounded": True,
    }


def decrypt_aes_gcm(token: str, key: str) -> Dict[str, Any]:
    """Verify and decrypt a kaalka+aes-256-gcm token."""
    decrypted = unseal_kaalka_aes_gcm(token, key)
    return {
        "decrypted": decrypted,
        "algorithm": KAALKA_AES_GCM_ALGORITHM,
        "deterministic": True,
        "bounded": True,
    }
