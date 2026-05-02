# Search Systems — Inverted Index, Elasticsearch, and Autocomplete

---

## 1. What It Is and the Problem It Solves

Standard databases are optimized for exact lookups and range queries. Search systems are optimized for a completely different problem: **finding which documents contain these words, ranked by relevance.**

```
SQL's worst case:
  SELECT * FROM articles WHERE content LIKE '%machine learning%';
  → Full table scan, no ranking, language-unaware, extremely slow on 10M articles

Search engine:
  GET /articles/_search  { query: { match: { content: "machine learning" } } }
  → Inverted index lookup: O(1) to find posting lists → ranking → top K results in <50ms
```

Search systems are also used for: faceted navigation (filter by brand + price range), autocomplete, fuzzy matching (typo correction), geospatial ("near me"), analytics aggregations.

---

## 2. How It Works

### Inverted Index — The Core Data Structure

```
Documents:
  Doc 1: "java spring boot tutorial"
  Doc 2: "spring framework dependency injection"
  Doc 3: "java concurrency patterns"

Inverted Index (after tokenization + normalization):
  "java"        → [Doc1, Doc3]
  "spring"      → [Doc1, Doc2]
  "boot"        → [Doc1]
  "tutorial"    → [Doc1]
  "framework"   → [Doc2]
  "dependency"  → [Doc2]
  "injection"   → [Doc2]
  "concurrent"  → [Doc3]  ← "concurrency" stemmed to "concurrent"
  "pattern"     → [Doc3]  ← "patterns" stemmed to "pattern"

Query "spring java":
  → Posting list for "spring": [Doc1, Doc2]
  → Posting list for "java":   [Doc1, Doc3]
  → Intersection or union depending on query type
  → Sort by relevance score
```

### Text Analysis Pipeline

```
Input: "Java Concurrency Patterns!"
            ↓
Tokenizer: ["Java", "Concurrency", "Patterns", "!"]
            ↓
Lowercase:  ["java", "concurrency", "patterns", "!"]
            ↓
Stop words removed: ["java", "concurrency", "patterns"]  (removed "the", "is", etc.)
            ↓
Stemmer (Porter/Snowball): ["java", "concurr", "pattern"]
  OR Lemmatizer (linguistic): ["java", "concurrent", "pattern"]
            ↓
Index terms: java → DocX, concurrent → DocX, pattern → DocX
```

### Relevance Scoring — TF-IDF and BM25

**TF-IDF** (classic):
$$\text{score}(t, d) = \text{TF}(t,d) \times \text{IDF}(t)$$
- **TF** (Term Frequency): how often does word `t` appear in document `d`? More = more relevant.
- **IDF** (Inverse Document Frequency): $\log(\frac{N}{\text{df}(t)})$ — how rare is this word across all documents? Rare words are more discriminative.

- "the" in a document: TF high, IDF near 0 (appears in every doc) → score ≈ 0
- "elasticsearch" in a document about search: TF high, IDF high → high score

**BM25** (Elasticsearch default since 5.0):
- Improvement over TF-IDF: handles document length normalization and term frequency saturation (10 occurrences vs 1 matters, but 100 vs 50 barely matters).
- More accurate for real-world search.

### Elasticsearch Architecture

```
Cluster
  │
  ├── Node 1 (Data + Master eligible)
  ├── Node 2 (Data + Master eligible)
  └── Node 3 (Data + Master eligible)

Index = logical collection (like a DB table)
  Index "articles"
    Shard 0 (Primary: Node1, Replica: Node2)
    Shard 1 (Primary: Node2, Replica: Node3)
    Shard 2 (Primary: Node3, Replica: Node1)

Write path:
  Client → Any node (coordinator) → Route to primary shard owner
  → Write to primary segment → Async replicate to replica

Read path:
  Client → Any node → Round-robin to primary OR replica for this shard
  → Each shard returns top K results → Coordinator merges + re-ranks globally
```

**Sharding in Elasticsearch:**
- Number of primary shards set at index creation — cannot change without reindex.
- Shard count = max parallelism for search.
- Rule of thumb: shard size 10–50GB; ~1 shard per node for even distribution.

### Elasticsearch Query DSL

```json
// Full-text match with filters
{
  "query": {
    "bool": {
      "must": [
        { "match": { "title": "elasticsearch tutorial" } }
      ],
      "filter": [
        { "term":  { "status": "published" } },
        { "range": { "publishedAt": { "gte": "2024-01-01" } } }
      ],
      "should": [
        { "term": { "tags": "java" } }   // Boosts score but not required
      ]
    }
  },
  "highlight": {
    "fields": { "title": {}, "body": {} }  // Highlight matching terms in response
  },
  "aggs": {
    "by_category": {
      "terms": { "field": "category.keyword", "size": 10 }  // Facets
    }
  },
  "from": 0, "size": 10
}
```

### Autocomplete / Typeahead

Three main approaches:

#### 1. Prefix Trie (In-Memory)
```
Terms indexed: "java", "javascript", "jakarta", "jean"

Trie:
  j
  ├── a
  │   ├── v
  │   │   ├── a  ✓ (java)
  │   │   └── a  s  c  r  i  p  t  ✓ (javascript)
  │   └── k  a  r  t  a  ✓ (jakarta)
  └── e  a  n  ✓ (jean)

Query "jav" → traverse j→a→v → return ["java", "javascript"]
O(prefix_length) lookup
```

#### 2. Elasticsearch Completion Suggester
```json
// Index mapping with completion type
{ "mappings": { "properties": {
  "suggest": { "type": "completion" }
}}}

// Suggest query
{ "suggest": {
  "title-suggest": {
    "prefix": "jav",
    "completion": { "field": "suggest", "size": 5 }
  }
}}
```

#### 3. Top-K Recent Queries (Redis Sorted Set)
```
ZADD suggestions <score> "java tutorial"   // Score = search frequency
ZADD suggestions <score> "javascript"
ZREVRANGEBYSCORE suggestions +inf -inf WITHSCORES LIMIT 0 5  // Top 5
```

For autocomplete with popularity: store `{term: query_count}` in Redis sorted set; use ZRANGEBYLEX for prefix scan.

### Fuzzy Search and Typo Tolerance

```json
// Allow edit distance 2 (e.g., "jva" → "java")
{ "query": { "fuzzy": {
  "title": { "value": "jva", "fuzziness": "AUTO" }
  // AUTO: 0 edits for 1-2 char, 1 edit for 3-5 char, 2 edits for 6+ char
}}}
```

**Levenshtein edit distance**: number of single-character edits (insert, delete, substitute) to transform one string to another.

---

## 3. Available as a Service

| Service | Notes |
|---------|-------|
| **Elasticsearch** | OSS (Apache 2.0 through v7.10; SSPL later); distributed search, analytics, Kibana UI |
| **OpenSearch** | AWS fork of Elasticsearch from v7.10; fully open source (Apache 2.0) |
| **Amazon OpenSearch Service** | Managed OpenSearch/Elasticsearch; auto-scaling, snapshots |
| **Elastic Cloud** | Managed Elasticsearch from Elastic; latest features, ML, Security |
| **Algolia** | SaaS search API; developer-friendly; instant search, relevance tuning, geo-search |
| **Typesense** | OSS alternative to Algolia; fast, typo-tolerant in-memory search |
| **Meilisearch** | OSS; developer-friendly; typo tolerance, faceting; self-hosted or cloud |
| **Solr** | Apache OSS; mature, config-heavy; often replaced by Elasticsearch |
| **Postgres Full-Text** | `tsvector` / `tsquery`; works well for <1M docs; no Elasticsearch needed for small scale |

---

## 4. How to Build From Scratch

### Search Index Sync Pattern

```java
// Event-driven sync: DB → Elasticsearch
@EventListener
public void onProductUpdated(ProductUpdatedEvent event) {
    Product product = productRepository.findById(event.getProductId()).orElseThrow();

    ProductDocument doc = ProductDocument.builder()
        .id(product.getId().toString())
        .title(product.getTitle())
        .description(product.getDescription())
        .category(product.getCategory())
        .price(product.getPrice())
        .tags(product.getTags())
        .suggest(product.getTitle())  // For autocomplete
        .build();

    elasticsearchOperations.save(doc);
}

@EventListener
public void onProductDeleted(ProductDeletedEvent event) {
    elasticsearchOperations.delete(event.getProductId().toString(), ProductDocument.class);
}
```

### Spring Data Elasticsearch Repository

```java
@Document(indexName = "products")
public class ProductDocument {
    @Id private String id;

    @Field(type = FieldType.Text, analyzer = "english")
    private String title;

    @Field(type = FieldType.Keyword)  // Exact match (no analysis)
    private String category;

    @Field(type = FieldType.Double)
    private double price;

    @CompletionField
    private Completion suggest;
}

public interface ProductSearchRepository extends ElasticsearchRepository<ProductDocument, String> {

    @Query("{\"bool\": {\"must\": [{\"match\": {\"title\": \"?0\"}}], " +
           "\"filter\": [{\"term\": {\"category\": \"?1\"}}]}}")
    Page<ProductDocument> searchByTitleAndCategory(String title, String category, Pageable pageable);
}
```

### Reindexing Pattern (Zero-Downtime)

```
// Aliases enable zero-downtime reindex:

Create: products_v2 (new index, new mapping)
Populate: reindex products_v1 → products_v2 (POST /_reindex API, can run in parallel)
Switch: alias products → products_v2 (atomic swap: remove v1, add v2)
Delete: products_v1 after verification

// All queries use alias "products" — never change code during reindex
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Mapping explosion** | Dynamic mapping creates thousands of fields from JSON keys → heap pressure → OOM | Disable dynamic mapping: `"dynamic": "strict"`; define explicit mappings |
| **Search index lag** | DB updated, Elasticsearch not yet synced → search returns stale results | Accept eventual consistency for search; show "results may be delayed" in UI; use CDC (Debezium) for low-lag sync |
| **Shard imbalance** | One shard gets most data (time-based index, all data for today goes to one shard) | Time-based index with rolling: `articles-2024.05*`; ILM (Index Lifecycle Management) rolls over at size limit |
| **Split brain** | Network partition; two Elasticsearch master-eligible nodes both elect themselves | Minimum master nodes: `discovery.zen.minimum_master_nodes = (N/2 + 1)` for v6; updated in v7+ |
| **N+1 per result** | App fetches search results (IDs only) then queries DB for each ID separately | Return full document from Elasticsearch or use `_source` filtering |
| **Cardinality explosion in aggregations** | `terms` aggregation on a high-cardinality field (session IDs) → huge memory | Limit `size` in terms aggregation; use `composite` aggregation for pagination; HyperLogLog cardinality |
| **Over-reliance on Elasticsearch for primary storage** | Elasticsearch not designed as primary DB (no ACID) | Postgres/MongoDB as primary; Elasticsearch as view/index; sync via events/CDC |

---

## 6. Interview Tradeoff Q&A

**Q: How would you design a search feature for an e-commerce platform with 10M products?**
> (1) Store product data in PostgreSQL as primary source of truth. (2) Sync to Elasticsearch via event-driven pipeline (product change events → Kafka topic → Elasticsearch consumer). (3) Index design: `products` index with fields: `title` (text, english analyzer), `brand` (keyword), `category` (keyword), `price` (double), `rating` (float), `tags` (keyword array), `suggest` (completion). (4) Queries: bool query with `match` on title, `filter` on category/brand/price range. (5) Facets: `terms` aggregation on category and brand. (6) Autocomplete: completion suggester on `suggest` field. (7) Zero-downtime mapping changes via index aliases.

**Q: What is the N+1 problem in search and how do you avoid it?**
> When Elasticsearch returns 20 result IDs and the application makes a separate DB round trip for each — 20+1=21 queries total. Solutions: (1) Store enough displayable fields in the Elasticsearch document to render the results list without a DB call (denormalization — title, price, image URL, category); (2) Use `_source` filtering to return only needed fields; (3) If DB fetch is necessary, fetch all 20 IDs in one batched query. The general principle: Elasticsearch documents should be pre-aggregated views, not just foreign keys.

**Q: How would you implement autocomplete that shows the top 5 popular searches?**
> Two-tier approach: (1) Elasticsearch completion suggester or prefix query on a dedicated field for fast prefix matching; (2) Redis sorted set for popularity ranking: ZADD/ZINCRBY on every search event; ZREVRANGE to get top suggestions. Combined: filter autocomplete candidates to those in the Redis top-K, or score them by Redis popularity. Alternatively: Elasticsearch terms aggregation on the query log index, pre-computed periodically and stored in a Redis sorted set for fast prefix retrieval. Update periodically via a batch job (every 5min) to keep suggestions fresh.

**Q: How does Elasticsearch handle distributed queries across shards?**
> Query execution is two-phase: (1) Query phase — the coordinator broadcasts the query to all relevant shards. Each shard searches locally and returns its top K document IDs + scores. The coordinator collects all results and keeps the global top K. (2) Fetch phase — the coordinator sends fetch requests to the shards holding those exact documents; shards return full `_source` or requested fields. This means every query touches all shards, so wasting shards increases overhead. Over-sharding is a common Elasticsearch mistake — fewer, larger shards are often faster.

---

## 7. When NOT to Use a Search Engine

- **For primary CRUD storage**: Elasticsearch is not ACID, doesn't support foreign keys, and its refresh rate (default 1s) means recent writes aren't immediately searchable. Never make it your primary database.
- **For simple filtering/sorting queries**: if your "search" is really `WHERE category='electronics' ORDER BY price DESC`, Postgres with a composite index is simpler, consistent, and faster.
- **For very small datasets (<100K documents)**: Postgres full-text search (`tsvector`, `GIN` index) is sufficient and avoids the operational complexity of an Elasticsearch cluster.
- **For exact-match lookups**: `SELECT * FROM users WHERE email = 'alice@example.com'` — a B-Tree index in Postgres is O(log N). Elasticsearch adds latency and complexity for no benefit here.
