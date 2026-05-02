# Training Issues - caching and read optimization

- Foundation: design cache-aside for product reads.
- Extensibility: add new read model with cache compatibility.
- Correctness: prevent stale reads on update paths.
- Quality: tune TTL/invalidation for p95 goals.
- Interview: explain cache consistency tradeoffs.
