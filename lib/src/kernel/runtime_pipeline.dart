import 'dart:collection';

import '../browser/extract_web.dart';
import '../crypto/kaalka_runtime.dart';
import '../determinism/fingerprint.dart';
import '../graph/runtime_graph.dart';
import '../kernel_runtime/runtime_contracts.dart';
import '../persistence/persistence_runtime.dart';

class PipelineGraphView {
  PipelineGraphView(this._raw);
  final Map<String, dynamic> _raw;

  List<dynamic> get nodes => List<dynamic>.from((_raw['nodes'] as List?) ?? []);
  List<dynamic> get edges => List<dynamic>.from((_raw['edges'] as List?) ?? []);
  Map<String, dynamic> toJson() => _raw;
}

class PipelineFingerprintView {
  PipelineFingerprintView({required this.domHash, required this.globalHash});
  final String domHash;
  final String globalHash;
}

/// Map-compatible result wrapper supporting both `res['pipeline_hash']` and
/// ergonomic getters (`res.pipelineHash`, `res.graph.nodes`, `res.encryptedSession`).
class PipelineResult extends MapBase<String, dynamic> {
  PipelineResult(this._inner, {this.encryptedSession = '', String? domHash})
      : _domHash = domHash ?? (_inner['pipeline_hash'] ?? '').toString();

  final Map<String, dynamic> _inner;
  final String encryptedSession;
  final String _domHash;

  String get pipelineHash => (_inner['pipeline_hash'] ?? '').toString();
  PipelineGraphView get graph => PipelineGraphView(
        Map<String, dynamic>.from(
            (_inner['unified_runtime_graph'] as Map?) ?? {}),
      );
  PipelineFingerprintView get fingerprint => PipelineFingerprintView(
        domHash: _domHash,
        globalHash:
            (_inner['global_runtime_fingerprint'] ?? pipelineHash).toString(),
      );

  @override
  dynamic operator [](Object? key) => _inner[key];
  @override
  void operator []=(String key, dynamic value) => _inner[key] = value;
  @override
  void clear() => _inner.clear();
  @override
  Iterable<String> get keys => _inner.keys;
  @override
  dynamic remove(Object? key) => _inner.remove(key);
}

String _detectKind(Map<String, dynamic> input) {
  final explicit = (input['sourceType'] ?? input['source_type']) as String?;
  if (explicit != null && explicit != 'auto') return explicit;
  final url = (input['url'] ?? '').toString();
  final path = (input['path'] ?? '').toString();
  final source = (input['source'] ?? '').toString();
  final src = url.isNotEmpty ? url : (path.isNotEmpty ? path : source);
  if (src.startsWith('http://') || src.startsWith('https://')) return 'web';
  if (RegExp(
    r'\.(pdf|docx|md|html|txt)$',
    caseSensitive: false,
  ).hasMatch(src)) {
    return 'document';
  }
  return 'text';
}

Future<PipelineResult> runCanonicalPipeline(
  dynamic input, {
  bool authenticated = false,
  String? sessionPath,
  String? encryptionKey,
  bool semanticRuntime = false,
}) async {
  final Map<String, dynamic> inputMap;
  Map<String, dynamic>? sessionObj;
  if (input is UniversalInput) {
    inputMap = input.toDict();
    sessionObj = input.session;
  } else if (input is Map<String, dynamic>) {
    inputMap = input;
    if (input['session'] is Map<String, dynamic>) {
      sessionObj = input['session'] as Map<String, dynamic>;
    }
  } else if (input is Map) {
    inputMap = Map<String, dynamic>.from(input);
  } else {
    throw ArgumentError(
      'runCanonicalPipeline expects UniversalInput or Map<String, dynamic>',
    );
  }

  final kind = _detectKind(inputMap);
  final url = (inputMap['url'] ?? '').toString();
  final path = (inputMap['path'] ?? '').toString();
  final source = (inputMap['source'] ?? '').toString();
  final target = url.isNotEmpty ? url : (path.isNotEmpty ? path : source);

  late Map<String, dynamic> extraction;
  if (kind == 'web') {
    extraction = await extractWeb(
      target,
      authenticated: authenticated,
      sessionPath: sessionPath,
      encryptionKey: encryptionKey,
      semanticRuntime: semanticRuntime,
    );
  } else {
    final graph = buildRuntimeGraph({
      'text': {'source': target},
    });
    extraction = {
      'bounded': true,
      'unified_runtime_graph': graph.toJson(),
      'graph': graph.toJson(),
      'runtime': {'available': false, 'kind': kind},
      'pipeline_hash': computeDeterministicHash({
        'target': target,
        'kind': kind,
      }),
    };
    extraction['global_runtime_fingerprint'] =
        computeRuntimePipelineFingerprint(extraction, graph);
  }

  var encryptedSession = '';
  if (sessionObj != null) {
    final key = encryptionKey ?? 'webweavex-session-default';
    encryptedSession =
        (encryptSessionState(sessionObj, key)['encrypted'] ?? '').toString();
  }

  return PipelineResult({
    ...extraction,
    'ingestion': {'kind': kind, 'target': target, 'bounded': true},
  }, encryptedSession: encryptedSession);
}
