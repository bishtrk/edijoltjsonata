package com.example.edi.transform;

import com.bazaarvoice.jolt.Chainr;
import com.bazaarvoice.jolt.JsonUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class JoltTransformer {
    public Object apply(Object input, List<Object> joltSpec) {
        if (joltSpec == null || joltSpec.isEmpty()) {
            return input;
        }
        Chainr chainr = Chainr.fromSpec(joltSpec);
        return chainr.transform(input);
    }

    @SuppressWarnings("unchecked")
    public List<Object> parseSpec(Object maybeJsonLike) {
        if (maybeJsonLike == null) return null;
        if (maybeJsonLike instanceof List) {
            return (List<Object>) maybeJsonLike;
        }
        if (maybeJsonLike instanceof String s) {
            return JsonUtils.jsonToList(s);
        }
        throw new IllegalArgumentException("Unsupported JOLT spec type: " + maybeJsonLike.getClass());
    }
}

