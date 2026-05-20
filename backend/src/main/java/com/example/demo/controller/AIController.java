package com.example.demo.controller;

import com.example.demo.model.PromptHistory;
import com.example.demo.repository.PromptHistoryRepository;
import com.example.demo.service.AIService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AIController {

    private final AIService aiService;
    private final PromptHistoryRepository historyRepository;

    public AIController(AIService aiService, PromptHistoryRepository historyRepository) {
        this.aiService = aiService;
        this.historyRepository = historyRepository;
    }

    public record PromptRequest(String prompt, String provider) {}
    public record AIResult(String provider, String prompt, String response) {}

    @PostMapping
    public ResponseEntity<?> completion(@RequestBody PromptRequest request) {
        if (request.prompt() == null || request.prompt().isBlank()) {
            return ResponseEntity.badRequest().body("Missing prompt in request body.");
        }

        try {
            String response = aiService.generate(request.prompt(), request.provider());
            String provider = request.provider() == null || request.provider().isBlank() ? "openai" : request.provider().toLowerCase();
            PromptHistory history = new PromptHistory(provider, request.prompt(), response);
            historyRepository.save(history);
            return ResponseEntity.ok(new AIResult(provider, request.prompt(), response));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body("AI request failed: " + ex.getMessage());
        }
    }
}
