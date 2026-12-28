from __future__ import annotations

import json
from typing import Any, Dict

from core.crypto.kaalka_aes_gcm import (
    KAALKA_AES_GCM_ALGORITHM,
    seal_kaalka_aes_gcm,
    unseal_kaalka_aes_gcm,
)

MAX_SESSION_BYTES = 10_000_000


def encrypt_session_state(
    session: Dict[str, Any],
    key: str,
) -> Dict[str, Any]:
    serialized = json.dumps(
        session,
        sort_keys=True,
        separators=(",", ":"),
        ensure_ascii=False,
    )[:MAX_SESSION_BYTES]

    sealed = seal_kaalka_aes_gcm(serialized, key)

    return {
        "encrypted": sealed,
        "algorithm": KAALKA_AES_GCM_ALGORITHM,
        "kdf": "PBKDF2-HMAC-SHA256",
        "cipher": "AES-256-GCM",
        "deterministic": True,
        "payload_type": "session",
        "bounded": True,
    }


def decrypt_session_state(
    payload: Dict[str, Any],
    key: str,
) -> Dict[str, Any]:
    ciphertext = str(payload.get("encrypted", ""))
    text = unseal_kaalka_aes_gcm(ciphertext, key)
    session = json.loads(text[:MAX_SESSION_BYTES])

    return {
        "session": session,
        "algorithm": KAALKA_AES_GCM_ALGORITHM,
        "deterministic": True,
        "bounded": True,
    }
