
How to run?
Start the application, then open terminal in the project root and run:
curl.exe -s -X POST "http://localhost:8080/ingest/json/CARRIER_X/BOOKING" -H "Content-Type: application/json" --data-binary "@src/main/resources/samplesbooking.json" | jq .

Mappings
- JOLT and JSONATA mappings are defined in SeededDemoConfig.java
-- You can override them at runtime by including a "mappingOverrides" object in the request body.
- Sample booking JSON and sample booking schema is provided in the resources directory

---

REST-only EDI PoC (Java 21 • Spring Boot 3 • Apache Camel • JOLT • JSONata)

Goal: Tiny, runnable PoC demonstrating Apache Camel driving a JSON-only ingest → validate → JOLT transform → JSONata rules → delivery pipeline for runtime experimentation.

What’s included
- Spring Boot 3 + Java 21 + Apache Camel route
- JSON Schema validation (networknt)
- JOLT mapping (seeded + request override)
- JSONata rules with injected `_lookup` (seeded `ports`)
- Optional local echo delivery (`/devecho`) toggled by `application.yml`

Run
- Prereqs: Java 21, Maven
- Start: `mvn spring-boot:run`

Endpoint
- `POST /ingest/json/{partner}/{type}`
  - Body is either canonical JSON only, or canonical JSON plus `mappingOverrides` object with optional `joltSpec` (array) and/or `jsonataExpr` (string).
  - Response is synchronous and includes `runId`, `status`, `canonical`, `target`, and stage `logs`.

Seeded mapping & lookups
- `partner=CARRIER_X`, `type=BOOKING`
- JOLT spec maps canonical fields → `target.shipment.*`
- JSONata sets `priority = HIGH` if weight > 20000 else `NORMAL`, and translates `pol`/`pod` via `_lookup.ports`

Validation
- Canonical schema: `src/main/resources/schemabooking.v1.json`
- Invalid requests respond with HTTP 400 and `status=VALIDATION_FAILED` including validation messages in `logs`.

Sample canonical JSON
```
cat src/main/resources/samplesbooking.json
```

Example: using seeded mapping
```
curl -s -X POST "http://localhost:8080/ingest/json/CARRIER_X/BOOKING" \
  -H 'Content-Type: application/json' \
  --data-binary @src/main/resources/samplesbooking.json | jq .
```

Example: override mapping at runtime
```
curl -s -X POST "http://localhost:8080/ingest/json/CARRIER_X/BOOKING" \
  -H 'Content-Type: application/json' \
  --data @- <<'JSON'
{
  "bookingId": "BKG7777777",
  "pol": "CNSHA",
  "pod": "DEHAM",
  "totalWeight": 12000,
  "mappingOverrides": {
    "joltSpec": [
      { "operation": "shift", "spec": { "bookingId": "ref.id", "pol": "origin", "pod": "dest" } }
    ],
    "jsonataExpr": "{\n  \"priority\": (totalWeight > 15000 ? \"HIGH\" : \"NORMAL\"),\n  \"originName\": _lookup.ports[origin],\n  \"destName\": _lookup.ports[dest]\n}"
  }
}
JSON
```

Optional local echo delivery
- Toggle in `application.yml`: `devecho.enabled: true`
- When enabled, the pipeline POSTs the transformed `target` to `http://localhost:${server.port}/devecho` inside the app and logs `delivered to devecho`.

Notes
- No persistence, no admin APIs, no CSV, no template versioning.
- Minimal POJOs (`PipelineResponse` only); request uses generic JSON maps.

