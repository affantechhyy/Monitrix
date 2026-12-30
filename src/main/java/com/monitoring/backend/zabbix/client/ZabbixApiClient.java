
package com.monitoring.backend.zabbix.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.atomic.AtomicLong;
import java.net.URI;

@Component
public class ZabbixApiClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    private final String apiUrl;
    private final String apiToken;

    private final AtomicLong requestId = new AtomicLong(1);

//    public ZabbixApiClient(
//            RestTemplateBuilder builder,
//            ObjectMapper objectMapper,
//            @Value("${zabbix.api-url:}") String apiUrl,
//            @Value("${zabbix.api-token:}") String apiToken) {
//
//        this.restTemplate = builder.build();
//        this.objectMapper = objectMapper;
//
//        this.apiUrl = apiUrl;
//        this.apiToken = apiToken;
//    }


    public ZabbixApiClient(
            RestTemplateBuilder builder,
            ObjectMapper objectMapper,
            @Value("${zabbix.api-url:}") String apiUrl,
            @Value("${zabbix.api-token:}") String apiToken) {

        this.restTemplate = builder.build();
        this.objectMapper = objectMapper;

        // Load and validate API URL
        this.apiUrl = apiUrl == null ? "" : apiUrl.trim();
        this.apiToken = apiToken;

        if (this.apiUrl.isBlank()) {
            throw new IllegalStateException(
                    "Zabbix API URL is missing."
            );
        }

        URI uri = URI.create(this.apiUrl);

        if (uri.getScheme() == null ||
                (!uri.getScheme().equalsIgnoreCase("http")
                        && !uri.getScheme().equalsIgnoreCase("https"))) {

            throw new IllegalStateException(
                    "Invalid Zabbix API URL: " + this.apiUrl
            );
        }

        System.out.println(
                "Zabbix API URL loaded: " + this.apiUrl
        );
    }


    public JsonNode call(String method, Object params) {

        if (apiUrl == null || apiUrl.isBlank()) {
            throw new IllegalStateException(
                    "Zabbix API URL is not configured");
        }

        if (apiToken == null || apiToken.isBlank()) {
            throw new IllegalStateException(
                    "Zabbix API token is not configured");
        }

        try {

            // Step 1: Build JSON-RPC request.

            ObjectNode request =
                    objectMapper.createObjectNode();

            request.put("jsonrpc", "2.0");
            request.put("method", method);

            JsonNode paramsNode =
                    objectMapper.valueToTree(params);

            request.set("params", paramsNode);

            long id = requestId.getAndIncrement();

            request.put("id", id);

            // Step 2: Convert JSON request into String.

            String requestBody =
                    objectMapper.writeValueAsString(request);

            // Step 3: Configure HTTP headers.

            HttpHeaders headers = new HttpHeaders();

            headers.setContentType(
                    MediaType.parseMediaType("application/json-rpc")
            );

            headers.setAccept(
                    java.util.List.of(
                            MediaType.APPLICATION_JSON,
                            MediaType.parseMediaType("application/json-rpc")
                    )
            );

            headers.setBearerAuth(apiToken);

            // Step 4: Create HTTP entity using String.

            HttpEntity<String> entity =
                    new HttpEntity<>(requestBody, headers);

            // Step 5: Send request to Zabbix API.

            ResponseEntity<String> response =
                    restTemplate.exchange(
                            apiUrl,
                            HttpMethod.POST,
                            entity,
                            String.class
                    );

            // Step 6: Read response.

            String responseBody = response.getBody();

            if (responseBody == null || responseBody.isBlank()) {

                throw new IllegalStateException(
                        "Empty response received from Zabbix");
            }

            // Step 7: Convert response String into JsonNode.

            JsonNode jsonResponse =
                    objectMapper.readTree(responseBody);

            // Step 8: Check Zabbix API errors.

            if (jsonResponse.has("error")) {

                JsonNode error = jsonResponse.path("error");

                throw new IllegalStateException(
                        "Zabbix API error: "
                                + error.path("message").asText()
                                + " | "
                                + error.path("data").asText()
                );
            }

            // Step 9: Return result.

            return jsonResponse.path("result");

        } catch (Exception e) {

            if (e instanceof IllegalStateException) {
                throw (IllegalStateException) e;
            }

            throw new IllegalStateException(
                    "Failed to communicate with Zabbix API: "
                            + e.getMessage(),
                    e
            );
        }
    }
}
