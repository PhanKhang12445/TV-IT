package com.example.demo.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AIService {

    @Value("${OPENAI_API_KEY:}")
    private String openaiKey;

    @Value("${GEMINI_API_KEY:}")
    private String geminiKey;

    @Value("${GEMINI_API_URL:}")
    private String geminiUrl;

    @Value("${AI_PROVIDER:openai}")
    private String defaultProvider;

    public String generate(String prompt, String provider) throws Exception {
        String actualProvider = provider == null || provider.isBlank() ? defaultProvider : provider.toLowerCase();

        if ("gemini".equals(actualProvider)) {
            return callGemini(prompt);
        }

        return callOpenAI(prompt);
    }

    private String callOpenAI(String prompt) throws Exception {
        if (openaiKey == null || openaiKey.isBlank()) {
            throw new IllegalStateException("OPENAI_API_KEY is not configured.");
        }

        String body = "{\"model\":\"gpt-4o-mini\",\"messages\":[{\"role\":\"user\",\"content\":\"" + prompt.replace("\"", "\\\"") + "\"}]}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.openai.com/v1/chat/completions"))
                .header("Authorization", "Bearer " + openaiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() >= 400) {
            throw new IllegalStateException("OpenAI error: " + response.body());
        }

        return response.body();
    }

    private String callGemini(String prompt) throws Exception {
        if (geminiKey == null || geminiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured.");
        }
        if (geminiUrl == null || geminiUrl.isBlank()) {
            throw new IllegalStateException("GEMINI_API_URL is not configured.");
        }

        String body = "{\"prompt\":\"" + prompt.replace("\"", "\\\"") + "\"}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(geminiUrl))
                .header("Authorization", "Bearer " + geminiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() >= 400) {
            throw new IllegalStateException("Gemini error: " + response.body());
        }

        return response.body();
    }
}
