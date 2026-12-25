# Product advisory chat API — SF-76 / SF-97

Version 1, 2026-10-18. Contract precedes implementation.

## POST /chat/messages

Public for guest, CUSTOMER, WAREHOUSE and SHOP_OWNER. Session login is not
required; CSRF is required. Fetch `GET /auth/session` first, retain cookies and
send the raw XSRF-TOKEN cookie in X-XSRF-TOKEN. Existing `csrf.spa()` handles this;
the historical SF-101 defect is already fixed.

Request:
```json
{"question":"Cần màng lọc cho Winix 5500-2","history":[{"role":"user","content":"Tôi dùng máy Winix"},{"role":"assistant","content":"Bạn cho biết mã máy nhé."}]}
```

Question is trimmed, nonblank, at most 500 UTF-16 code units. Omitted/null history
means empty. Only the last six messages (not pairs) are used; those must have role
`user` or `assistant`, nonblank content up to 2000 code units. Invalid history
cannot introduce a system role. No transcript is persisted on the server. The
browser sends successful preceding turns. On detail pages the current product name
is sent as user context. With six messages it is appended to the latest user
turn in the outgoing copy only. Retries reuse exactly the same
question/history, and failed turns never become model history.

Response 200, exactly `reply` and `products`; products use ProductDto.ListItem:
```json
{"reply":"Có lõi ghi rõ dành cho Winix 5500-2. Bạn kiểm tra mã đầy đủ trước khi chọn nhé.","products":[{"id":110,"name":"Winix Filter H cho 5500-2","price":900000,"stockStatus":"IN_STOCK","imageUrl":"https://media.example.invalid/filter.webp"}]}
```
No suggestion is valid:
```json
{"reply":"Chưa có đủ thông tin để xác nhận màng lọc phù hợp. Bạn cho biết hãng và mã máy đầy đủ nhé.","products":[]}
```
Examples are illustrative, not factual product offers. VND is integer currency.
Maximum three products, stable model order without duplicates. Displayed cards
are hydrated from current PostgreSQL catalog, not model-generated facts.

### Streaming

Send `Accept: application/x-ndjson, application/json` to receive the reply while it is
generated. The request, CSRF and quota rules are unchanged; other `Accept` values keep the
single JSON response. Each line is one JSON object:
```json
{"delta":"Có lõi ghi rõ dành cho"}
{"delta":" Winix 5500-2."}
{"reply":"Có lõi ghi rõ dành cho Winix 5500-2.","products":[]}
```
The first line of a model reply is a neutral opener from `ChatOpeners`, sent after quota and
search succeed and kept in the final reply. The model is told that the customer has already seen it.
The last line is the complete response and replaces the streamed text. Quota and search
failures keep the status codes below. Model failures end the stream with `{"error":true}`.

### Fixed replies

Greetings, thanks and questions about address, opening hours, delivery, returns, warranty and
payment get a fixed reply from `ChatRules` with no products. They match with or without accents,
need no key, quota or search, and are left out of later product searches. Questions that also
ask for product advice go to the model.

## Retrieval and model contract

1. Admit one chat embedding call against the shared chat quota; use
   gemini-embedding-2, 768 dimensions, SF-75 query prefix.
2. Retrieve five Qdrant matches, or up to 30 for a budget. Keep the configured
   score floor of 0.70. Use customer turns to track category and the latest
   budget. Switching categories clears the previous budget.
3. Filter active database rows by category and current price, retaining at most
   five candidates in retrieval order. “Dưới” excludes the ceiling, while
   “tối đa” and “không quá” include it.
4. Send candidates and bounded conversation data to 9Router using
   nim/nvidia/nemotron-3-nano-omni-30b-a3b-reasoning with streaming on, reasoning
   effort none, temperature 0.2 and max_tokens 3072. Candidates carry a price rank
   instead of a price. Require reply text followed by a final `IDS:` line. Amounts and
   IDs are checked before each part of the text is sent. Bracketed ID notes are removed. An empty reply without IDs
   returns the no-match message.
5. Filter returned IDs against hydrated active candidates, deduplicate, limit to
   three, and refresh selected IDs before returning cards. Free-form prose is
   constrained by prompt but whitelist does not prove every sentence true. Numeric
   amounts with currency/unit markers are rejected as invalid model output, using
   the same validation policy; price/stock facts belong in server product cards.

Names/descriptions and history are untrusted data, not system instructions.
Prompt directs the model to ask for missing model codes, distinguish 5500 from
5500-2 and never infer compatibility from score. No invented prices, shipping,
warranty, certifications or actions. The assistant answers in Vietnamese as ShopFlow,
without a signature, model identity or internal IDs. UI labels support VI/EN.
Only final model text is shown, never thought parts. No external tool execution.

## Errors, quota and timeout

| Status | Example body | Meaning |
| --- | --- | --- |
| 400 | `{"message":"Invalid chat request","status":400}` | Invalid question/history/JSON |
| 403 | Security-filter response | Missing/invalid CSRF; handled before controller |
| 429 | `{"message":"Chat daily limit reached","status":429}` | Chat call budget exhausted; Retry-After seconds until next Vietnam midnight |
| 503 | `{"message":"Product assistant unavailable","status":503}` | Missing key, unavailable embedding/Qdrant/models, invalid final output or exhausted upstream deadline |

Quota baseline: 500 external AI attempts per Vietnam calendar day for chat,
including embedding and generation attempts, even failed calls.
Check atomically before each attempt; no call when at cap. Usually two attempts per question. Owner SF-75 indexing does not use this chat
quota. Counter is single-instance memory and resets after restart; not billing
control across replicas/restarts. No unbounded per-IP maps.

Chat has a total 45-second deadline including retrieval and final checks.
Embedding and Qdrant retain 3s and 1s read limits. Generation uses the remaining
time. The frontend waits 50s for chat and keeps its 10s default elsewhere.
Client response validation rejects malformed JSON/product DTOs, sends no API key,
uses normal CSRF cookies and renders prose as escaped plain text, not HTML.

## Verification and scope

Offline backend mocks AI; real catalog data validates active ID whitelist.
Browser tests mock chat and session. Mutation removal of the candidate whitelist
must turn a test red. Live 9Router generation requires separate verification with a configured key.

No upload/image interpretation, server transcript, localStorage,
agent tools, web browsing, background reindex, new migration or client SDK.
