package com.example.edi.demo;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
public class SeededDemoConfig {

    @Bean
    public SeededMappingRegistry mappingRegistry() {
        SeededMappingRegistry registry = new SeededMappingRegistry();

        // Simple JOLT spec: canonical -> target.shipment.*
        List<Object> joltSpec = List.of(
                Map.of(
                        "operation", "shift",
                        "spec", Map.of(
                                "bookingId", "shipment.bookingId",
                                "pol", "shipment.pol",
                                "pod", "shipment.pod",
                                "totalWeight", "shipment.weight.total"
                        )
                )
        );

        // JSONata expression: add priority based on weight, and translate ports using lookup
        String jsonataExpr = "{\n" +
                "  \"priority\": (shipment.weight.total > 20000 ? \"HIGH\" : \"NORMAL\"),\n" +
                "  \"shipment\": {\n" +
                "    \"bookingId\": shipment.bookingId,\n" +
                "    \"pol\": shipment.pol,\n" +
                "    \"pod\": shipment.pod,\n" +
                "    \"polName\": _lookup.ports[shipment.pol],\n" +
                "    \"podName\": _lookup.ports[shipment.pod],\n" +
                "    \"weight\": shipment.weight\n" +
                "  }\n" +
                "}";

        registry.put("CARRIER_X", "BOOKING", new SeededMappingRegistry.Mapping(joltSpec, jsonataExpr));
        return registry;
    }

    @Bean
    public Map<String, Object> seededLookups() {
        Map<String, Object> root = new HashMap<>();
        Map<String, String> ports = new HashMap<>();
        ports.put("SGSIN", "Singapore");
        ports.put("CNSHA", "Shanghai");
        ports.put("NLRTM", "Rotterdam");
        ports.put("DEHAM", "Hamburg");
        root.put("ports", ports);
        return root;
    }
}

