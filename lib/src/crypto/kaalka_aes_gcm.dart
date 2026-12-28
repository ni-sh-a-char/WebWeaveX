/// Kaalka v5 + PBKDF2-HMAC-SHA256 + AES-256-GCM authenticated sealing (pure Dart).
/// Byte-identical across Python, JavaScript, Dart, Java, and Kotlin.
library;

import 'dart:convert';
import 'dart:typed_data';

import 'package:crypto/crypto.dart';

import '../determinism/normalization.dart';
import '../determinism/stable_serialize.dart';
import 'kaalka_runtime.dart' show decryptValue, encryptValue;

const String kaalkaAesGcmPrefix = 'kaalka-gcm-v1:';
const String kaalkaAesGcmAlgorithm = 'kaalka+aes-256-gcm';
const int kaalkaPbkdf2Iterations = 100000;
final Uint8List _saltContext = Uint8List.fromList(
  utf8.encode('webweavex-kaalka-aes256gcm-v1:'),
);
final Uint8List _aadBytes = Uint8List.fromList(
  utf8.encode('webweavex-kaalka-v5+aes-256-gcm'),
);

/// RFC 2898 PBKDF2-HMAC-SHA256 key derivation.
Uint8List pbkdf2HmacSha256(
  Uint8List password,
  Uint8List salt,
  int iterations,
  int dkLen,
) {
  final hmac = Hmac(sha256, password);
  final out = Uint8List(dkLen);
  var outOffset = 0;
  var blockIndex = 1;

  while (outOffset < dkLen) {
    final blockInput = Uint8List(salt.length + 4)
      ..setAll(0, salt)
      ..[salt.length] = (blockIndex >> 24) & 0xff
      ..[salt.length + 1] = (blockIndex >> 16) & 0xff
      ..[salt.length + 2] = (blockIndex >> 8) & 0xff
      ..[salt.length + 3] = blockIndex & 0xff;

    var u = Uint8List.fromList(hmac.convert(blockInput).bytes);
    final t = Uint8List.fromList(u);

    for (var i = 1; i < iterations; i++) {
      u = Uint8List.fromList(hmac.convert(u).bytes);
      for (var j = 0; j < t.length; j++) {
        t[j] ^= u[j];
      }
    }

    final take =
        (dkLen - outOffset) < t.length ? (dkLen - outOffset) : t.length;
    out.setRange(outOffset, outOffset + take, t);
    outOffset += take;
    blockIndex++;
  }
  return out;
}

/// Derive deterministic 32-byte AES-256 key matching Python/JS/Java/Kotlin.
Uint8List deriveAesGcmKey(String key) {
  final normalized = normalizeRuntimeValue(key);
  final saltInput = Uint8List.fromList([
    ..._saltContext,
    ...utf8.encode(normalized),
  ]);
  final salt = Uint8List.fromList(
    sha256.convert(saltInput).bytes.sublist(0, 16),
  );
  return pbkdf2HmacSha256(
    Uint8List.fromList(utf8.encode(key)),
    salt,
    kaalkaPbkdf2Iterations,
    32,
  );
}

/// Layer Kaalka v5 inside PBKDF2-HMAC-SHA256 + AES-256-GCM.
String sealKaalkaAesGcm(String plaintext, String key) {
  final innerB64 = encryptValue(plaintext, key);
  final innerBytes = Uint8List.fromList(utf8.encode(innerB64));
  final aesKey = deriveAesGcmKey(key);
  final iv = Uint8List.fromList(
    Hmac(sha256, aesKey).convert(innerBytes).bytes.sublist(0, 12),
  );
  final ctAndTag = _Aes256Gcm(aesKey).encrypt(iv, innerBytes, _aadBytes);
  final combined = Uint8List(12 + ctAndTag.length)
    ..setAll(0, iv)
    ..setAll(12, ctAndTag);
  return '$kaalkaAesGcmPrefix${base64Encode(combined)}';
}

/// Verify AES-256-GCM tag, decrypt, and unwrap Kaalka v5 (with legacy fallback).
String unsealKaalkaAesGcm(String token, String key) {
  if (!token.startsWith(kaalkaAesGcmPrefix)) {
    final dec = decryptValue(token, key);
    return dec is String ? dec : stableSerialize(dec);
  }
  final raw = base64Decode(token.substring(kaalkaAesGcmPrefix.length));
  if (raw.length < 12 + 16) {
    throw const FormatException('Invalid kaalka-gcm-v1 envelope: truncated');
  }
  final iv = Uint8List.sublistView(raw, 0, 12);
  final ctAndTag = Uint8List.sublistView(raw, 12);
  final aesKey = deriveAesGcmKey(key);
  final innerBytes = _Aes256Gcm(aesKey).decrypt(iv, ctAndTag, _aadBytes);
  final innerB64 = utf8.decode(innerBytes);
  final dec = decryptValue(innerB64, key);
  return dec is String ? dec : stableSerialize(dec);
}

Map<String, dynamic> encryptAesGcm(dynamic value, String key) {
  final serialized = stableSerialize(value);
  final sealed = sealKaalkaAesGcm(serialized, key);
  return <String, dynamic>{
    'encrypted': sealed,
    'algorithm': kaalkaAesGcmAlgorithm,
    'kdf': 'PBKDF2-HMAC-SHA256',
    'cipher': 'AES-256-GCM',
    'deterministic': true,
    'bounded': true,
  };
}

Map<String, dynamic> decryptAesGcm(String token, String key) {
  final decrypted = unsealKaalkaAesGcm(token, key);
  return <String, dynamic>{
    'decrypted': decrypted,
    'algorithm': kaalkaAesGcmAlgorithm,
    'deterministic': true,
    'bounded': true,
  };
}

// ===========================================================================
// Pure-Dart FIPS-197 AES-256 + NIST SP 800-38D GCM implementation
// ===========================================================================

class _Aes256 {
  _Aes256(Uint8List key) : _rk = _expandKey(key);

  final Uint32List _rk;

  static const List<int> _sbox = <int>[
    0x63,
    0x7c,
    0x77,
    0x7b,
    0xf2,
    0x6b,
    0x6f,
    0xc5,
    0x30,
    0x01,
    0x67,
    0x2b,
    0xfe,
    0xd7,
    0xab,
    0x76,
    0xca,
    0x82,
    0xc9,
    0x7d,
    0xfa,
    0x59,
    0x47,
    0xf0,
    0xad,
    0xd4,
    0xa2,
    0xaf,
    0x9c,
    0xa4,
    0x72,
    0xc0,
    0xb7,
    0xfd,
    0x93,
    0x26,
    0x36,
    0x3f,
    0xf7,
    0xcc,
    0x34,
    0xa5,
    0xe5,
    0xf1,
    0x71,
    0xd8,
    0x31,
    0x15,
    0x04,
    0xc7,
    0x23,
    0xc3,
    0x18,
    0x96,
    0x05,
    0x9a,
    0x07,
    0x12,
    0x80,
    0xe2,
    0xeb,
    0x27,
    0xb2,
    0x75,
    0x09,
    0x83,
    0x2c,
    0x1a,
    0x1b,
    0x6e,
    0x5a,
    0xa0,
    0x52,
    0x3b,
    0xd6,
    0xb3,
    0x29,
    0xe3,
    0x2f,
    0x84,
    0x53,
    0xd1,
    0x00,
    0xed,
    0x20,
    0xfc,
    0xb1,
    0x5b,
    0x6a,
    0xcb,
    0xbe,
    0x39,
    0x4a,
    0x4c,
    0x58,
    0xcf,
    0xd0,
    0xef,
    0xaa,
    0xfb,
    0x43,
    0x4d,
    0x33,
    0x85,
    0x45,
    0xf9,
    0x02,
    0x7f,
    0x50,
    0x3c,
    0x9f,
    0xa8,
    0x51,
    0xa3,
    0x40,
    0x8f,
    0x92,
    0x9d,
    0x38,
    0xf5,
    0xbc,
    0xb6,
    0xda,
    0x21,
    0x10,
    0xff,
    0xf3,
    0xd2,
    0xcd,
    0x0c,
    0x13,
    0xec,
    0x5f,
    0x97,
    0x44,
    0x17,
    0xc4,
    0xa7,
    0x7e,
    0x3d,
    0x64,
    0x5d,
    0x19,
    0x73,
    0x60,
    0x81,
    0x4f,
    0xdc,
    0x22,
    0x2a,
    0x90,
    0x88,
    0x46,
    0xee,
    0xb8,
    0x14,
    0xde,
    0x5e,
    0x0b,
    0xdb,
    0xe0,
    0x32,
    0x3a,
    0x0a,
    0x49,
    0x06,
    0x24,
    0x5c,
    0xc2,
    0xd3,
    0xac,
    0x62,
    0x91,
    0x95,
    0xe4,
    0x79,
    0xe7,
    0xc8,
    0x37,
    0x6d,
    0x8d,
    0xd5,
    0x4e,
    0xa9,
    0x6c,
    0x56,
    0xf4,
    0xea,
    0x65,
    0x7a,
    0xae,
    0x08,
    0xba,
    0x78,
    0x25,
    0x2e,
    0x1c,
    0xa6,
    0xb4,
    0xc6,
    0xe8,
    0xdd,
    0x74,
    0x1f,
    0x4b,
    0xbd,
    0x8b,
    0x8a,
    0x70,
    0x3e,
    0xb5,
    0x66,
    0x48,
    0x03,
    0xf6,
    0x0e,
    0x61,
    0x35,
    0x57,
    0xb9,
    0x86,
    0xc1,
    0x1d,
    0x9e,
    0xe1,
    0xf8,
    0x98,
    0x11,
    0x69,
    0xd9,
    0x8e,
    0x94,
    0x9b,
    0x1e,
    0x87,
    0xe9,
    0xce,
    0x55,
    0x28,
    0xdf,
    0x8c,
    0xa1,
    0x89,
    0x0d,
    0xbf,
    0xe6,
    0x42,
    0x68,
    0x41,
    0x99,
    0x2d,
    0x0f,
    0xb0,
    0x54,
    0xbb,
    0x16,
  ];

  static const List<int> _rcon = <int>[
    0x01,
    0x02,
    0x04,
    0x08,
    0x10,
    0x20,
    0x40,
    0x80,
    0x1b,
    0x36,
  ];

  static int _subWord(int w) =>
      (_sbox[(w >> 24) & 0xff] << 24) |
      (_sbox[(w >> 16) & 0xff] << 16) |
      (_sbox[(w >> 8) & 0xff] << 8) |
      _sbox[w & 0xff];

  static int _rotWord(int w) => ((w << 8) | ((w >> 24) & 0xff)) & 0xffffffff;

  static Uint32List _expandKey(Uint8List key) {
    final rk = Uint32List(60);
    for (var i = 0; i < 8; i++) {
      rk[i] = (key[4 * i] << 24) |
          (key[4 * i + 1] << 16) |
          (key[4 * i + 2] << 8) |
          key[4 * i + 3];
    }
    for (var i = 8; i < 60; i++) {
      var temp = rk[i - 1];
      if (i % 8 == 0) {
        temp = _subWord(_rotWord(temp)) ^ (_rcon[(i ~/ 8) - 1] << 24);
      } else if (i % 8 == 4) {
        temp = _subWord(temp);
      }
      rk[i] = (rk[i - 8] ^ temp) & 0xffffffff;
    }
    return rk;
  }

  static int _xtime(int a) => ((a << 1) ^ ((a & 0x80) != 0 ? 0x1b : 0)) & 0xff;

  static int _mul(int a, int b) {
    var p = 0;
    var aa = a;
    var bb = b;
    for (var i = 0; i < 8; i++) {
      if ((bb & 1) != 0) p ^= aa;
      aa = _xtime(aa);
      bb >>= 1;
    }
    return p;
  }

  Uint8List encryptBlock(Uint8List input) {
    final s = Uint8List.fromList(input);
    _addRoundKey(s, 0);

    for (var round = 1; round < 14; round++) {
      for (var i = 0; i < 16; i++) {
        s[i] = _sbox[s[i]];
      }
      _shiftRows(s);
      _mixColumns(s);
      _addRoundKey(s, round * 4);
    }

    for (var i = 0; i < 16; i++) {
      s[i] = _sbox[s[i]];
    }
    _shiftRows(s);
    _addRoundKey(s, 56);
    return s;
  }

  void _addRoundKey(Uint8List s, int rkOffset) {
    for (var col = 0; col < 4; col++) {
      final w = _rk[rkOffset + col];
      s[4 * col] ^= (w >> 24) & 0xff;
      s[4 * col + 1] ^= (w >> 16) & 0xff;
      s[4 * col + 2] ^= (w >> 8) & 0xff;
      s[4 * col + 3] ^= w & 0xff;
    }
  }

  void _shiftRows(Uint8List s) {
    // row 1
    var t = s[1];
    s[1] = s[5];
    s[5] = s[9];
    s[9] = s[13];
    s[13] = t;
    // row 2
    t = s[2];
    s[2] = s[10];
    s[10] = t;
    t = s[6];
    s[6] = s[14];
    s[14] = t;
    // row 3
    t = s[15];
    s[15] = s[11];
    s[11] = s[7];
    s[7] = s[3];
    s[3] = t;
  }

  void _mixColumns(Uint8List s) {
    for (var c = 0; c < 4; c++) {
      final i = c * 4;
      final a0 = s[i], a1 = s[i + 1], a2 = s[i + 2], a3 = s[i + 3];
      s[i] = _mul(a0, 2) ^ _mul(a1, 3) ^ a2 ^ a3;
      s[i + 1] = a0 ^ _mul(a1, 2) ^ _mul(a2, 3) ^ a3;
      s[i + 2] = a0 ^ a1 ^ _mul(a2, 2) ^ _mul(a3, 3);
      s[i + 3] = _mul(a0, 3) ^ a1 ^ a2 ^ _mul(a3, 2);
    }
  }
}

class _Aes256Gcm {
  _Aes256Gcm(Uint8List key)
      : _aes = _Aes256(key),
        _h = _Aes256(key).encryptBlock(Uint8List(16));

  final _Aes256 _aes;
  final Uint8List _h;

  Uint8List encrypt(Uint8List iv, Uint8List plaintext, Uint8List aad) {
    final j0 = _computeJ0(iv);
    final ctr0 = Uint8List.fromList(j0);
    _inc32(ctr0);
    final ct = _gctr(ctr0, plaintext);
    final tag = _computeTag(j0, aad, ct);
    return Uint8List(ct.length + 16)
      ..setAll(0, ct)
      ..setAll(ct.length, tag);
  }

  Uint8List decrypt(Uint8List iv, Uint8List ctAndTag, Uint8List aad) {
    if (ctAndTag.length < 16) {
      throw const FormatException('AES-GCM tag missing');
    }
    final ct = Uint8List.sublistView(ctAndTag, 0, ctAndTag.length - 16);
    final tag = Uint8List.sublistView(ctAndTag, ctAndTag.length - 16);
    final j0 = _computeJ0(iv);
    final expectedTag = _computeTag(j0, aad, ct);
    var diff = 0;
    for (var i = 0; i < 16; i++) {
      diff |= tag[i] ^ expectedTag[i];
    }
    if (diff != 0) {
      throw StateError('AES-256-GCM authentication tag mismatch');
    }
    final ctr0 = Uint8List.fromList(j0);
    _inc32(ctr0);
    return _gctr(ctr0, ct);
  }

  Uint8List _computeJ0(Uint8List iv) {
    final j0 = Uint8List(16);
    j0.setAll(0, iv);
    j0[15] = 1;
    return j0;
  }

  void _inc32(Uint8List block) {
    for (var i = 15; i >= 12; i--) {
      final v = (block[i] + 1) & 0xff;
      block[i] = v;
      if (v != 0) break;
    }
  }

  Uint8List _gctr(Uint8List icb, Uint8List input) {
    if (input.isEmpty) return Uint8List(0);
    final out = Uint8List(input.length);
    final cb = Uint8List.fromList(icb);
    for (var off = 0; off < input.length; off += 16) {
      final ks = _aes.encryptBlock(cb);
      final end = (off + 16 < input.length) ? off + 16 : input.length;
      for (var i = off; i < end; i++) {
        out[i] = input[i] ^ ks[i - off];
      }
      _inc32(cb);
    }
    return out;
  }

  Uint8List _computeTag(Uint8List j0, Uint8List aad, Uint8List ct) {
    final aadPad = (16 - (aad.length % 16)) % 16;
    final ctPad = (16 - (ct.length % 16)) % 16;
    final s = Uint8List(aad.length + aadPad + ct.length + ctPad + 16);
    s.setAll(0, aad);
    s.setAll(aad.length + aadPad, ct);

    final aadBits = aad.length * 8;
    final ctBits = ct.length * 8;
    final lenOff = aad.length + aadPad + ct.length + ctPad;
    _putUint64BE(s, lenOff, aadBits);
    _putUint64BE(s, lenOff + 8, ctBits);

    final ghash = _ghash(s);
    return _gctr(j0, ghash);
  }

  void _putUint64BE(Uint8List buf, int off, int value) {
    final hi = (value ~/ 0x100000000) & 0xffffffff;
    final lo = value & 0xffffffff;
    buf[off] = (hi >> 24) & 0xff;
    buf[off + 1] = (hi >> 16) & 0xff;
    buf[off + 2] = (hi >> 8) & 0xff;
    buf[off + 3] = hi & 0xff;
    buf[off + 4] = (lo >> 24) & 0xff;
    buf[off + 5] = (lo >> 16) & 0xff;
    buf[off + 6] = (lo >> 8) & 0xff;
    buf[off + 7] = lo & 0xff;
  }

  Uint8List _ghash(Uint8List data) {
    final y = Uint8List(16);
    for (var off = 0; off < data.length; off += 16) {
      for (var i = 0; i < 16; i++) {
        y[i] ^= data[off + i];
      }
      _gfMul(y, _h);
    }
    return y;
  }

  void _gfMul(Uint8List x, Uint8List h) {
    final z = Uint8List(16);
    final v = Uint8List.fromList(h);
    for (var i = 0; i < 128; i++) {
      final byteIdx = i >> 3;
      final bitMask = 0x80 >> (i & 7);
      if ((x[byteIdx] & bitMask) != 0) {
        for (var j = 0; j < 16; j++) {
          z[j] ^= v[j];
        }
      }
      final lsb = v[15] & 1;
      for (var j = 15; j > 0; j--) {
        v[j] = ((v[j] >> 1) | ((v[j - 1] & 1) << 7)) & 0xff;
      }
      v[0] = (v[0] >> 1) & 0xff;
      if (lsb != 0) {
        v[0] ^= 0xe1;
      }
    }
    x.setAll(0, z);
  }
}
