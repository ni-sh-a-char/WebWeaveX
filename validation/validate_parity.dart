import 'dart:io';

import 'package:webweavex/webweavex.dart';
import 'package:webweavex/src/crypto/kaalka_aes_gcm.dart';

void _expect(bool cond, String msg) {
  if (!cond) {
    stderr.writeln('FAIL: $msg');
    exit(1);
  }
}

Future<void> main() async {
  final obj = <String, dynamic>{
    'b': 2,
    'a': 1,
    'float_val': 0.1 + 0.2,
    'text': 'hello 🚀',
  };
  const expectedSer =
      '{"a":1,"b":2,"float_val":0.30000000000000004,"text":"hello 🚀"}';
  const expectedHash =
      '66b3a03533924d1444e75a3f90dc9f04777baa01bbe459326653831f72cd1044';
  const expectedKaalka =
      'XgZGCCEZFQxNDicgGxJXXmJVaVVtWWUcNSwrMS8wMTIzNDU2Nzg5Ojs8PUI7MoV3i4g3UDmAfoaHiz0OvrqhRKA=';

  _expect(stableSerialize(obj) == expectedSer, 'stableSerialize mismatch');
  _expect(computeDeterministicHash(obj) == expectedHash, 'SHA-256 mismatch');
  _expect(
    encryptValue(obj, 'secret-session-key') == expectedKaalka,
    'Kaalka v5 mismatch',
  );

  final sealed = sealKaalkaAesGcm(expectedSer, 'secret-session-key');
  _expect(
    sealed.startsWith(kaalkaAesGcmPrefix),
    'Missing kaalka-gcm-v1 prefix',
  );
  _expect(
    unsealKaalkaAesGcm(sealed, 'secret-session-key') == expectedSer,
    'AES-256-GCM unseal mismatch',
  );
  _expect(
    unsealKaalkaAesGcm(expectedKaalka, 'secret-session-key') == expectedSer,
    'Legacy Kaalka v5 fallback mismatch',
  );

  final input = UniversalInput(
    source: 'hello dart',
    sourceType: 'text',
    session: {'auth_token': 'tok'},
  );
  final res = await runCanonicalPipeline(input);
  _expect(res.pipelineHash.length == 64, 'pipelineHash length');
  _expect(
    res.encryptedSession.startsWith(kaalkaAesGcmPrefix),
    'pipeline encryptedSession',
  );

  print('Dart cross-language parity validation PASSED.');
}
