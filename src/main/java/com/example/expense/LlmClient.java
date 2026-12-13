package com.example.expense;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

/** Thin client for an OpenAI-compatible chat + embeddings API using java.net.http.HttpClient. */
@Service
public class LlmClient {

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${llm.base-url}") private String baseUrl;
    @Value("${llm.api-key}") private String apiKey;
    @Value("${llm.chat-model}") private String chatModel;
    @Value("${llm.embedding-model}") private String embeddingModel;

    public String chat(String system, String user) throws Exception {
        JsonNode res = post("/chat/completions", Map.of(
                "model", chatModel,
                "temperature", 0,
                "messages", List.of(
                        Map.of("role", "system", "content", system),
                        Map.of("role", "user", "content", user))));
        return res.path("choices").path(0).path("message").path("content").asText();
    }

    public float[] embed(String text) throws Exception {
        JsonNode vec = post("/embeddings", Map.of("model", embeddingModel, "input", text))
                .path("data").path(0).path("embedding");
        float[] out = new float[vec.size()];
        for (int i = 0; i < out.length; i++) out[i] = (float) vec.get(i).asDouble();
        return out;
    }

    private JsonNode post(String path, Object body) throws Exception {
        if (apiKey == null || apiKey.isBlank()) throw new IllegalStateException("LLM_API_KEY is not set.");
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() / 100 != 2) throw new IllegalStateException("LLM error " + resp.statusCode() + ": " + resp.body());
        return mapper.readTree(resp.body());
    }
}
