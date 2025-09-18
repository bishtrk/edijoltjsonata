package com.example.edi.ingest;

import com.example.edi.demo.SeededMappingRegistry;
import org.apache.camel.ProducerTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/ingest")
public class IngestController {
    private final ProducerTemplate template;
    private final SeededMappingRegistry mappingRegistry;
    private final Map<String, Object> seededLookups; // injected as _lookup

    public IngestController(ProducerTemplate template, SeededMappingRegistry mappingRegistry, @Qualifier("seededLookups") Map<String, Object> seededLookups) {
        this.template = template;
        this.mappingRegistry = mappingRegistry;
        this.seededLookups = seededLookups;
    }

    @PostMapping("/json/{partner}/{type}")
    public ResponseEntity<PipelineResponse> ingest(
            @PathVariable String partner,
            @PathVariable String type,
            @RequestBody Map<String, Object> body
    ) {
        String runId = UUID.randomUUID().toString();
        List<String> logs = new ArrayList<>();

        // Split canonical vs mappingOverrides (if present)
        Map<String, Object> canonical = new LinkedHashMap<>(body);
        Map<String, Object> overrides = null;
        if (canonical.containsKey("mappingOverrides") && canonical.get("mappingOverrides") instanceof Map) {
            overrides = (Map<String, Object>) canonical.remove("mappingOverrides");
        }

        // Find seeded mapping
        var seeded = mappingRegistry.get(partner, type);
        List<Object> joltSpec = null;
        String jsonataExpr = null;
        if (seeded != null) {
            joltSpec = seeded.getJoltSpec();
            jsonataExpr = seeded.getJsonataExpr();
        }
        Map<String, Object> headers = new HashMap<>();

        // Apply overrides if provided
        if (overrides != null) {
            if (overrides.containsKey("joltSpec")) {
                Object spec = overrides.get("joltSpec");
                if (spec instanceof List) joltSpec = (List<Object>) spec;
                else if (spec instanceof String) {
                    // Pass string through; route will parse
                    // Store in headers later as string
                    joltSpec = null;
                    headers.put("joltSpec", (String) spec);
                }
            }
            if (overrides.containsKey("jsonataExpr")) {
                jsonataExpr = Objects.toString(overrides.get("jsonataExpr"), null);
            }
            logs.add("applied mappingOverrides");
        }

        headers.put("runId", runId);
        headers.put("partner", partner);
        headers.put("type", type);
        headers.put("logs", logs);
        if (!headers.containsKey("joltSpec")) headers.put("joltSpec", joltSpec);
        headers.put("jsonataExpr", jsonataExpr);
        headers.put("_lookup", seededLookups);

        PipelineResponse response = template.requestBodyAndHeaders("direct:ingestPipeline", canonical, headers, PipelineResponse.class);
        if (response == null) {
            response = new PipelineResponse();
            response.setRunId(runId);
            response.setStatus("FAILED");
            response.setCanonical(canonical);
            response.setLogs(logs);
            logs.add("pipeline returned null response");
        }

        HttpStatus status = "VALIDATION_FAILED".equals(response.getStatus()) ? HttpStatus.BAD_REQUEST : HttpStatus.OK;
        return new ResponseEntity<>(response, status);
    }
}
