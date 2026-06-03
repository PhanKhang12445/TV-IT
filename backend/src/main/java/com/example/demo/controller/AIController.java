package com.example.demo.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.model.JapaneseEntry;
import com.example.demo.model.PromptHistory;
import com.example.demo.repository.PromptHistoryRepository;
import com.example.demo.service.AIService;
import com.example.demo.service.JapaneseEntryService;

@RestController
@RequestMapping("/api/ai")
public class AIController {

    private static final Logger log = LoggerFactory.getLogger(AIController.class);

    private final AIService aiService;
    private final JapaneseEntryService entryService;
    private final PromptHistoryRepository historyRepository;

    public AIController(
            AIService aiService,
            JapaneseEntryService entryService,
            PromptHistoryRepository historyRepository
    ) {
        this.aiService = aiService;
        this.entryService = entryService;
        this.historyRepository = historyRepository;
    }

    public record PromptRequest(String prompt, String provider) {}
    public record AIResult(
            String provider,
            String prompt,
            String normalizedPrompt,
            String response,
            String source,
            boolean fromCache,
            Long hitCount,
            int extractedEntryCount
    ) {}

    @PostMapping
    public ResponseEntity<?> completion(@RequestBody PromptRequest request) {
        if (request.prompt() == null || request.prompt().isBlank()) {
            return ResponseEntity.badRequest().body("Missing prompt in request body.");
        }

        try {
            String provider = request.provider() == null || request.provider().isBlank() ? "openai" : request.provider().toLowerCase();
            String normalizedPrompt = entryService.normalizePrompt(request.prompt());

            var cachedEntry = entryService.findCached(normalizedPrompt);
            if (cachedEntry.isPresent()) {
                JapaneseEntry entry = entryService.recordCacheHit(cachedEntry.get());
                int extractedEntryCount = syncExtractedEntriesForCachedPrompt(request.prompt(), entry.getResponse());
                return ResponseEntity.ok(new AIResult(
                        entry.getProvider(),
                        entry.getOriginalPrompt(),
                        entry.getNormalizedPrompt(),
                        entry.getResponse(),
                        "DATABASE",
                        true,
                        entry.getHitCount(),
                        extractedEntryCount
                ));
            }

            String response = aiService.generate(request.prompt(), provider);
            JapaneseEntry entry = entryService.saveNewEntry(provider, request.prompt(), normalizedPrompt, response);
            PromptHistory history = new PromptHistory(provider, request.prompt(), response);
            historyRepository.save(history);
            int extractedEntryCount = extractAndSaveEntries(provider, request.prompt(), response);
            return ResponseEntity.ok(new AIResult(
                    entry.getProvider(),
                    entry.getOriginalPrompt(),
                    entry.getNormalizedPrompt(),
                    entry.getResponse(),
                    entry.getSource(),
                    false,
                    entry.getHitCount(),
                    extractedEntryCount
            ));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body("AI request failed: " + ex.getMessage());
        }
    }

    private int extractAndSaveEntries(String provider, String prompt, String response) {
        if (!entryService.shouldExtractTerms(prompt)) {
            return 0;
        }

        try {
            var extractedEntries = aiService.extractImportantEntries(prompt, provider);
            return entryService.saveExtractedEntries(provider, prompt, response, extractedEntries);
        } catch (Exception ex) {
            log.warn("Could not extract important entries from prompt.", ex);
            return 0;
        }
    }

    private int syncExtractedEntriesForCachedPrompt(String prompt, String response) {
        if (!entryService.shouldExtractTerms(prompt)) {
            return 0;
        }

        return entryService.saveRealExamplesForContainedEntries(prompt, entryService.extractDialogueTranslation(response));
    }

    @PostMapping("/raw")
    public ResponseEntity<?> raw(@RequestBody(required = false) String body) {
        System.out.println("[AIController.raw] Raw request body: " + body);
        if (body == null) {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).body("no body");
        }
        return ResponseEntity.ok(body);
    }
}
