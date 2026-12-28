import pytest
from cryptography.exceptions import InvalidTag

from core.crypto.kaalka_aes_gcm import (
    KAALKA_AES_GCM_ALGORITHM,
    KAALKA_AES_GCM_PREFIX,
    decrypt_aes_gcm,
    derive_aes_gcm_key,
    encrypt_aes_gcm,
    seal_kaalka_aes_gcm,
    unseal_kaalka_aes_gcm,
)
from core.crypto.kaalka_runtime_engine import encrypt_value
from core.crypto.kaalka_session_engine import (
    decrypt_session_state,
    encrypt_session_state,
)


def test_pbkdf2_key_length_and_determinism():
    k1 = derive_aes_gcm_key("master-secret")
    k2 = derive_aes_gcm_key("master-secret")
    assert len(k1) == 32
    assert k1 == k2
    assert k1 != derive_aes_gcm_key("other-secret")


def test_seal_and_unseal_deterministic_and_authenticated():
    sealed1 = seal_kaalka_aes_gcm("hello-secret", "k1")
    sealed2 = seal_kaalka_aes_gcm("hello-secret", "k1")
    assert sealed1.startswith(KAALKA_AES_GCM_PREFIX)
    assert sealed1 == sealed2
    assert unseal_kaalka_aes_gcm(sealed1, "k1") == "hello-secret"


def test_tamper_and_wrong_key_rejected():
    sealed = seal_kaalka_aes_gcm('{"token":"abc"}', "right-key")
    with pytest.raises(InvalidTag):
        unseal_kaalka_aes_gcm(sealed, "wrong-key")

    # Flip one byte in the base64 ciphertext body
    raw = bytearray(__import__("base64").b64decode(sealed[len(KAALKA_AES_GCM_PREFIX) :]))
    raw[-1] ^= 0xFF
    tampered = KAALKA_AES_GCM_PREFIX + __import__("base64").b64encode(bytes(raw)).decode("ascii")
    with pytest.raises(InvalidTag):
        unseal_kaalka_aes_gcm(tampered, "right-key")


def test_legacy_kaalka_v5_backwards_compatible():
    legacy = encrypt_value('{"legacy":true}', "legacy-key")["encrypted"]
    assert not legacy.startswith(KAALKA_AES_GCM_PREFIX)
    assert unseal_kaalka_aes_gcm(legacy, "legacy-key") == '{"legacy":true}'


def test_encrypt_aes_gcm_envelope():
    env = encrypt_aes_gcm({"a": 1, "b": "x"}, "k")
    assert env["algorithm"] == KAALKA_AES_GCM_ALGORITHM
    assert env["kdf"] == "PBKDF2-HMAC-SHA256"
    assert env["cipher"] == "AES-256-GCM"
    assert env["deterministic"] is True
    dec = decrypt_aes_gcm(env["encrypted"], "k")
    assert dec["decrypted"] == '{"a":1,"b":"x"}'


def test_session_state_uses_kaalka_aes_gcm():
    sess = {"auth_token": "tok_123", "cookies": [{"name": "sid", "value": "xyz"}]}
    enc = encrypt_session_state(sess, "sess-key")
    assert enc["algorithm"] == KAALKA_AES_GCM_ALGORITHM
    assert enc["encrypted"].startswith(KAALKA_AES_GCM_PREFIX)
    dec = decrypt_session_state(enc, "sess-key")
    assert dec["session"] == sess
