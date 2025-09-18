package com.example.edi.ingest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Set;

@Component
public class ValidationProcessor implements Processor {
    private final ObjectMapper mapper = new ObjectMapper();
    private final JsonSchema schema;

    public ValidationProcessor() {
        try {
            JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
            InputStream is = new ClassPathResource("schemabooking.v1.json").getInputStream();
            this.schema = factory.getSchema(is);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load JSON schema", e);
        }
    }

    @Override
    public void process(Exchange exchange) throws Exception {
        Object body = exchange.getMessage().getBody();
        JsonNode node = mapper.valueToTree(body);
        Set<ValidationMessage> errors = schema.validate(node);
        if (!errors.isEmpty()) {
            StringBuilder sb = new StringBuilder("Validation failed: ");
            errors.forEach(err -> sb.append(err.getMessage()).append("; "));
            throw new IllegalArgumentException(sb.toString());
        }
    }
}

