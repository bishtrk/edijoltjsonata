package com.example.edi.transform;

import com.api.jsonata4java.Expression;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class JsonataTransformer {
    private final ObjectMapper mapper = new ObjectMapper();

    public Object apply(Object input, String jsonataExpr, Map<String, Object> injected) throws Exception {
        if (jsonataExpr == null || jsonataExpr.isBlank()) {
            return input;
        }
        JsonNode in = mapper.valueToTree(input);
        if (injected != null && in.isObject()) {
            ((ObjectNode) in).set("_lookup", mapper.valueToTree(injected));
        }
        Expression expr = Expression.jsonata(jsonataExpr);
        JsonNode out = expr.evaluate(in);
        if (out == null || out.isNull()) {
            return input; // no-op if expression produces null
        }
        return mapper.convertValue(out, Object.class);
    }
}
