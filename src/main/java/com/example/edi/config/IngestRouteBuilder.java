package com.example.edi.config;

import com.bazaarvoice.jolt.JsonUtils;
import com.example.edi.ingest.PipelineResponse;
import com.example.edi.ingest.ValidationProcessor;
import com.example.edi.transform.JoltTransformer;
import com.example.edi.transform.JsonataTransformer;
import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class IngestRouteBuilder extends RouteBuilder {

    private final ValidationProcessor validator;
    private final JoltTransformer jolt;
    private final JsonataTransformer jsonata;

    @Value("${devecho.enabled:false}")
    boolean devEchoEnabled;

    @Value("${devecho.url:http://localhost:${server.port}/devecho}")
    String devEchoUrl;

    public IngestRouteBuilder(ValidationProcessor validator, JoltTransformer jolt, JsonataTransformer jsonata) {
        this.validator = validator;
        this.jolt = jolt;
        this.jsonata = jsonata;
    }

    @Override
    public void configure() {
        from("direct:ingestPipeline")
                .routeId("ingest-json-pipeline")
                .process(exchange -> ensureLogs(exchange))
                .doTry()
                    .process(validator)
                    .process(exchange -> addLog(exchange, "validation OK"))
                .doCatch(Exception.class)
                    .process(exchange -> {
                        addLog(exchange, "validation failed: " + exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class).getMessage());
                        PipelineResponse resp = baseResponse(exchange);
                        resp.setStatus("VALIDATION_FAILED");
                        exchange.getMessage().setBody(resp);
                    })
                    .stop()
                .end()

                // Apply JOLT if provided
                .process(exchange -> {
                    Object body = exchange.getMessage().getBody();
                    Object specHdr = exchange.getMessage().getHeader("joltSpec");
                    List<Object> joltSpec = null;
                    if (specHdr instanceof List<?> l) {
                        joltSpec = (List<Object>) l;
                    } else if (specHdr instanceof String s && !s.isBlank()) {
                        joltSpec = JsonUtils.jsonToList(s);
                    }
                    try {
                        Object target = jolt.apply(body, joltSpec);
                        exchange.setProperty("target", target);
                        addLog(exchange, joltSpec != null ? "applied jolt" : "no jolt spec; passthrough");
                    } catch (Exception e) {
                        addLog(exchange, "jolt failed: " + e.getMessage());
                        throw e;
                    }
                })

                // Apply JSONata if provided
                .process(exchange -> {
                    String expr = exchange.getMessage().getHeader("jsonataExpr", String.class);
                    Object target = exchange.getProperty("target");
                    Map<String, Object> lookup = exchange.getMessage().getHeader("_lookup", Map.class);
                    try {
                        Object out = jsonata.apply(target, expr, lookup);
                        exchange.setProperty("target", out);
                        addLog(exchange, (expr != null && !expr.isBlank()) ? "applied jsonata" : "no jsonata; passthrough");
                    } catch (Exception e) {
                        addLog(exchange, "jsonata failed: " + e.getMessage());
                        throw e;
                    }
                })

                // Optionally POST to devecho inside the app
                .choice()
                    .when(exchange -> devEchoEnabled)
                        .setBody(exchange -> exchange.getProperty("target"))
                        .toD(devEchoUrl)
                        .process(exchange -> addLog(exchange, "delivered to devecho"))
                    .otherwise()
                        .process(exchange -> addLog(exchange, "delivery no-op (echo disabled)"))
                .end()

                // Build response
                .process(exchange -> {
                    PipelineResponse resp = baseResponse(exchange);
                    resp.setStatus("DELIVERED");
                    resp.setTarget(exchange.getProperty("target"));
                    exchange.getMessage().setBody(resp);
                });
    }

    @SuppressWarnings("unchecked")
    private static void ensureLogs(Exchange exchange) {
        List<String> logs = exchange.getMessage().getHeader("logs", List.class);
        if (logs == null) {
            logs = new ArrayList<>();
            exchange.getMessage().setHeader("logs", logs);
        }
    }

    @SuppressWarnings("unchecked")
    private static void addLog(Exchange exchange, String msg) {
        List<String> logs = exchange.getMessage().getHeader("logs", List.class);
        if (logs != null) logs.add(msg);
    }

    @SuppressWarnings("unchecked")
    private static PipelineResponse baseResponse(Exchange exchange) {
        PipelineResponse resp = new PipelineResponse();
        resp.setRunId(exchange.getMessage().getHeader("runId", String.class));
        resp.setCanonical(exchange.getMessage().getBody(Map.class));
        resp.setLogs(exchange.getMessage().getHeader("logs", List.class));
        return resp;
    }
}
