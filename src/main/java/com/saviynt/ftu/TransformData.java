package com.saviynt.ftu;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.*;
import java.util.regex.Pattern;

public class TransformData {

    private final JsonNode config;

    public TransformData(Properties prop) throws Exception {
        // Parse JSON config from properties
        String jsonConfig = prop.getProperty("transform.config");
        ObjectMapper mapper = new ObjectMapper();
        this.config = mapper.readTree(jsonConfig);
    }

    public List<Map<String, String>> applyTransform(List<Map<String, String>> inputData) {
        List<Map<String, String>> transformedData = new ArrayList<>();

        // Get header mapping and delimiter from config
        Map<String, String> headerMapping = new HashMap<>();
        JsonNode mappingNode = config.get("headerMapping");
        mappingNode.fields().forEachRemaining(e -> headerMapping.put(e.getKey(), e.getValue().asText()));

        String multiValueDelimiter = config.has("multiValueDelimiter")
                ? config.get("multiValueDelimiter").asText()
                : ";";

        Pattern multiDelimPattern = Pattern.compile(Pattern.quote(multiValueDelimiter));

        for (Map<String, String> originalRow : inputData) {
            // Step 1: Rename headers
            Map<String, String> mappedRow = new HashMap<>();
            for (Map.Entry<String, String> entry : originalRow.entrySet()) {
                String originalHeader = entry.getKey();
                String newHeader = headerMapping.getOrDefault(originalHeader, originalHeader);
                mappedRow.put(newHeader, entry.getValue());
            }

            // Step 2: Identify multi-value columns
            boolean hasMultiValue = false;
            List<String> multiValues = new ArrayList<>();
            String multiValueKey = null;

            for (Map.Entry<String, String> entry : mappedRow.entrySet()) {
                if (entry.getValue() != null && entry.getValue().contains(multiValueDelimiter)) {
                    hasMultiValue = true;
                    multiValueKey = entry.getKey();
                    multiValues = Arrays.asList(multiDelimPattern.split(entry.getValue()));
                    break; // process one multi-value column at a time
                }
            }

            if (hasMultiValue && multiValueKey != null) {
                for (String mv : multiValues) {
                    Map<String, String> splitRow = new HashMap<>(mappedRow);
                    splitRow.put(multiValueKey, mv.trim());
                    transformedData.add(splitRow);
                }
            } else {
                transformedData.add(mappedRow);
            }
        }

        return transformedData;
    }
}
