# WebWeaveX (Early Architecture & Docusaurus Archive)

> **Archival Notice:** This `SDK` branch preserves the early monorepo architecture draft and Docusaurus site skeleton (`website/`). For the active production SDKs (`webweavex` v3.0.1 Python, v3.0.0 JavaScript/Dart/Java/Kotlin), visit the [`main`](https://github.com/ni-sh-a-char/WebWeaveX) branch and [live documentation portal](https://ni-sh-a-char.github.io/WebWeaveX/).

WebWeaveX is a deterministic runtime cognition engine that turns the public web into structured knowledge, runtime graphs, encrypted sessions, and semantic knowledge graphs.

## Vision

- Provide a robust, extensible, and scalable web intelligence stack.
- Deliver high-quality structured data from diverse web sources with strong compliance and observability.
- Enable downstream AI workflows including RAG, dataset generation, and knowledge graphs.
- Offer consistent developer experience through SDKs, CLI, and plugins.

## Architecture Overview

WebWeaveX is organized as a monorepo with clear system boundaries:

- `crawler_engine/`: Core crawling runtime and network primitives
- `frontier/` and `scheduler/`: URL queueing, politeness, and scheduling
- `parser/`, `extractor/`, `content_cleaner/`: Content parsing and normalization
- `semantic/`, `knowledge_graph/`, `link_graph/`: Understanding and graph generation
- `rag/`: Chunking, embedding prep, and dataset export
- `ai/`: Semantic understanding and research agents
- `distributed/`: Coordinator, workers, and queue for horizontal scaling
- `sdk/`: Multi-language SDKs with identical APIs
- `cli/`: Command-line interface
- `docs/` and `website/`: Documentation and public site

## Example Usage

Python SDK (planned API):

```python
from webweavex import WebWeaveX

engine = WebWeaveX()
result = engine.crawl("https://example.com")
print(result.documents[0].text)
```

CLI:

```bash
webweavex crawl https://example.com
webweavex rag https://example.com
webweavex research "open-source vector databases"
```

## Status

Phase 0 is complete: repository initialized with the monorepo structure. Implementation proceeds in incremental phases with full testing and documentation.
