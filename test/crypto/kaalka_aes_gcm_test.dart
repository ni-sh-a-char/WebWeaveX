import 'dart:convert';
import 'dart:typed_data';

import 'package:test/test.dart';
import 'package:webweavex/src/crypto/kaalka_aes_gcm.dart';
import 'package:webweavex/webweavex.dart';

void main() {
  test('PBKDF2-HMAC-SHA256 derives deterministic 32-byte key', () {
    final k1 = deriveAesGcmKey('master-secret');
    final k2 = deriveAesGcmKey('master-secret');
    expect(k1.length, 32);
    expect(k1, equals(k2));
    expect(k1, isNot(equals(deriveAesGcmKey('other-secret'))));
  });

  test(
    'seal and unseal with AES-256-GCM are deterministic and authenticated',
    () {
      final s1 = sealKaalkaAesGcm('hello-secret', 'k1');
      final s2 = sealKaalkaAesGcm('hello-secret', 'k1');
      expect(s1.startsWith(kaalkaAesGcmPrefix), isTrue);
      expect(s1, equals(s2));
      expect(unsealKaalkaAesGcm(s1, 'k1'), equals('hello-secret'));
    },
  );

  test('AES-256-GCM rejects tampered ciphertext or wrong key', () {
    final sealed = sealKaalkaAesGcm('{"token":"abc"}', 'right-key');
    expect(() => unsealKaalkaAesGcm(sealed, 'wrong-key'), throwsStateError);

    final raw = Uint8List.fromList(
      base64Decode(sealed.substring(kaalkaAesGcmPrefix.length)),
    );
    raw[raw.length - 1] ^= 0xff;
    final tampered = '$kaalkaAesGcmPrefix${base64Encode(raw)}';
    expect(() => unsealKaalkaAesGcm(tampered, 'right-key'), throwsStateError);
  });

  test('legacy Kaalka v5 decryption remains backwards compatible', () {
    final legacy = encryptValue('{"legacy":true}', 'legacy-key');
    expect(legacy.startsWith(kaalkaAesGcmPrefix), isFalse);
    expect(unsealKaalkaAesGcm(legacy, 'legacy-key'), equals('{"legacy":true}'));
  });

  test('encryptSessionState uses Kaalka v5 + AES-256-GCM', () {
    final sess = <String, dynamic>{
      'auth_token': 'tok_123',
      'cookies': [
        {'name': 'sid', 'value': 'xyz'},
      ],
    };
    final enc = encryptSessionState(sess, 'sess-key');
    expect(enc['algorithm'], kaalkaAesGcmAlgorithm);
    expect(enc['cipher'], 'AES-256-GCM');
    expect(enc['kdf'], 'PBKDF2-HMAC-SHA256');
    expect((enc['encrypted'] as String).startsWith(kaalkaAesGcmPrefix), isTrue);
    final dec = decryptSessionState(enc, 'sess-key');
    expect(dec['session'], equals(sess));
  });
}
