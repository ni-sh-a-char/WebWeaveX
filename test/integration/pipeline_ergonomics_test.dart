import 'package:test/test.dart';
import 'package:webweavex/webweavex.dart';

void main() {
  test(
    'runCanonicalPipeline accepts UniversalInput and exposes properties',
    () async {
      final inp = UniversalInput(
        source: 'hello dart pipeline',
        sourceType: 'text',
        session: {'auth_token': 'tok_abc'},
      );
      final res = await runCanonicalPipeline(inp);
      expect(res['pipeline_hash'], equals(res.pipelineHash));
      expect(res.pipelineHash.length, 64);
      expect(res.graph.nodes, isA<List<dynamic>>());
      expect(res.encryptedSession.startsWith('kaalka-gcm-v1:'), isTrue);
      expect(res.fingerprint.globalHash.length, 64);
      expect(res.fingerprint.globalHash,
          equals(res['global_runtime_fingerprint']));
    },
  );
}
