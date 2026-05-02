# Search Autocomplete

## Goal
Return top relevant suggestions within 50ms.

## Core Design
- Prefix index (completion suggester / trie).
- Popularity ranking from query logs.
- Typo tolerance with edit distance.

## APIs
- `GET /suggest?q=jav&limit=10`

## Scaling Notes
- Precompute top-N by prefix.
- Keep index updates near real-time.
- Protect against abusive query floods.