package com.example.demo.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.example.demo.model.JapaneseEntry;
import com.example.demo.repository.JapaneseEntryRepository;
import com.example.demo.service.AIService.ExtractedEntry;

@Service
public class JapaneseEntryService {

    private static final String CACHE_VERSION = "it-v12-term-real-example-clean::";
    private static final String MODEL_EXAMPLE_HEADING = "V\u00ed d\u1ee5:";
    private static final String REAL_EXAMPLE_HEADING = "V\u00ed d\u1ee5 th\u1ef1c t\u1ebf:";
    private static final String DIALOGUE_TRANSLATION_HEADING = "B\u1ea3n d\u1ecbch \u0111o\u1ea1n h\u1ed9i tho\u1ea1i:";
    private static final String FALLBACK_REAL_EXAMPLE_TRANSLATION = "Xem ngh\u0129a trong ph\u1ea7n gi\u1ea3i th\u00edch \u0111o\u1ea1n h\u1ed9i tho\u1ea1i g\u1ed1c.";

    private final JapaneseEntryRepository entryRepository;

    public JapaneseEntryService(JapaneseEntryRepository entryRepository) {
        this.entryRepository = entryRepository;
    }

    public String normalizePrompt(String prompt) {
        String normalizedPrompt = Normalizer.normalize(prompt, Normalizer.Form.NFKC)
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
        return CACHE_VERSION + normalizedPrompt;
    }

    public Optional<JapaneseEntry> findCached(String normalizedPrompt) {
        return entryRepository.findByNormalizedPrompt(normalizedPrompt);
    }

    public JapaneseEntry saveNewEntry(String provider, String prompt, String normalizedPrompt, String response) {
        JapaneseEntry entry = new JapaneseEntry(provider, prompt.trim(), normalizedPrompt, response);
        return entryRepository.save(entry);
    }

    public int saveExtractedEntries(String provider, String originalPrompt, String originalResponse, List<ExtractedEntry> extractedEntries) {
        int affectedCount = 0;
        String originalNormalizedPrompt = normalizePrompt(originalPrompt);
        String dialogueTranslation = extractDialogueTranslation(originalResponse);

        for (ExtractedEntry extractedEntry : extractedEntries) {
            String term = extractedEntry.term();
            if (term == null || term.isBlank()) {
                continue;
            }

            String normalizedTerm = normalizePrompt(term);
            if (normalizedTerm.equals(originalNormalizedPrompt)) {
                continue;
            }

            String responseWithRealExample = appendRealExample(
                    normalizeModelExampleHeading(extractedEntry.response()),
                    originalPrompt,
                    chooseRealExampleTranslation(dialogueTranslation, extractedEntry.realExampleVi())
            );

            Optional<JapaneseEntry> existingEntry = entryRepository.findByNormalizedPrompt(normalizedTerm);
            if (existingEntry.isPresent()) {
                JapaneseEntry entry = existingEntry.get();
                String updatedResponse = appendRealExample(
                        normalizeModelExampleHeading(entry.getResponse()),
                        originalPrompt,
                        chooseRealExampleTranslation(dialogueTranslation, extractedEntry.realExampleVi())
                );
                if (!updatedResponse.equals(entry.getResponse())) {
                    entry.updateResponse(updatedResponse);
                    entryRepository.save(entry);
                    affectedCount++;
                }
                continue;
            }

            entryRepository.save(new JapaneseEntry(provider, term.trim(), normalizedTerm, responseWithRealExample));
            affectedCount++;
        }

        return affectedCount + saveRealExamplesForContainedEntries(originalPrompt, dialogueTranslation);
    }

    public boolean shouldExtractTerms(String prompt) {
        String normalizedPrompt = prompt == null ? "" : prompt.trim();
        return normalizedPrompt.contains("\n")
                || normalizedPrompt.contains("\u3002")
                || normalizedPrompt.length() >= 18;
    }

    public JapaneseEntry recordCacheHit(JapaneseEntry entry) {
        entry.recordHit();
        String cleanedResponse = removeDuplicateRealExamples(entry.getResponse());
        if (!cleanedResponse.equals(entry.getResponse())) {
            entry.updateResponse(cleanedResponse);
        }
        return entryRepository.save(entry);
    }

    private String normalizeModelExampleHeading(String response) {
        return response
                .replace("Vi du Nhat - Viet:", MODEL_EXAMPLE_HEADING)
                .replace("Vi du:", MODEL_EXAMPLE_HEADING);
    }

    private String appendRealExample(String response, String originalPrompt, String realExampleVi) {
        String trimmedPrompt = originalPrompt == null ? "" : originalPrompt.trim();
        String cleanedResponse = removeDuplicateRealExamples(response);
        String vietnamese = realExampleVi == null || realExampleVi.isBlank()
                ? FALLBACK_REAL_EXAMPLE_TRANSLATION
                : realExampleVi.trim();

        if (trimmedPrompt.isBlank()) {
            return cleanedResponse;
        }

        if (compactWhitespace(cleanedResponse).contains(compactWhitespace(trimmedPrompt))) {
            if (FALLBACK_REAL_EXAMPLE_TRANSLATION.equals(vietnamese)) {
                return cleanedResponse;
            }
            cleanedResponse = removeRealExampleForPrompt(cleanedResponse, trimmedPrompt);
        }

        return cleanedResponse.stripTrailing()
                + "\n\n"
                + REAL_EXAMPLE_HEADING
                + "\n- JP: "
                + trimmedPrompt.replace("\r\n", "\n").replace("\n", "\n  ")
                + "\n  VI: "
                + vietnamese;
    }

    private String compactWhitespace(String value) {
        return value == null ? "" : value.replaceAll("\\s+", "");
    }

    private String removeDuplicateRealExamples(String response) {
        if (response == null || !response.contains(REAL_EXAMPLE_HEADING)) {
            return response;
        }

        List<String> mainLines = new ArrayList<>();
        Map<String, String> realExampleSectionsByJapanese = new LinkedHashMap<>();
        List<String> currentRealExampleLines = null;

        for (String line : response.replace("\r\n", "\n").split("\n", -1)) {
            String trimmedLine = line.trim();
            if (REAL_EXAMPLE_HEADING.equals(trimmedLine)) {
                saveRealExampleSection(realExampleSectionsByJapanese, currentRealExampleLines);
                currentRealExampleLines = new ArrayList<>();
                currentRealExampleLines.add(REAL_EXAMPLE_HEADING);
                continue;
            }

            if (currentRealExampleLines != null && isSectionHeading(trimmedLine)) {
                saveRealExampleSection(realExampleSectionsByJapanese, currentRealExampleLines);
                currentRealExampleLines = null;
            }

            if (currentRealExampleLines == null) {
                mainLines.add(line);
            } else {
                currentRealExampleLines.add(line);
            }
        }
        saveRealExampleSection(realExampleSectionsByJapanese, currentRealExampleLines);

        if (realExampleSectionsByJapanese.isEmpty()) {
            return response;
        }

        String mainContent = String.join("\n", mainLines).stripTrailing();
        return mainContent + "\n\n" + String.join("\n\n", realExampleSectionsByJapanese.values());
    }

    private boolean isSectionHeading(String trimmedLine) {
        return !trimmedLine.isBlank()
                && trimmedLine.endsWith(":")
                && !trimmedLine.startsWith("-")
                && !trimmedLine.startsWith("JP:")
                && !trimmedLine.startsWith("VI:");
    }

    private void saveRealExampleSection(Map<String, String> sectionsByJapanese, List<String> sectionLines) {
        if (sectionLines == null || sectionLines.size() <= 1) {
            return;
        }

        String section = String.join("\n", sectionLines).strip();
        String key = extractJapaneseExampleKey(section);
        String existingSection = sectionsByJapanese.get(key);
        if (existingSection == null || hasSpecificVietnameseExample(section) && !hasSpecificVietnameseExample(existingSection)) {
            sectionsByJapanese.put(key, section);
        }
    }

    private String extractJapaneseExampleKey(String section) {
        StringBuilder japanese = new StringBuilder();
        boolean readingJapanese = false;
        for (String line : section.split("\n")) {
            String trimmedLine = line.trim();
            if (trimmedLine.startsWith("- JP:")) {
                readingJapanese = true;
                japanese.append(trimmedLine.substring(5).trim());
                continue;
            }
            if (trimmedLine.startsWith("JP:")) {
                readingJapanese = true;
                japanese.append(trimmedLine.substring(3).trim());
                continue;
            }
            if (trimmedLine.startsWith("VI:")) {
                break;
            }
            if (readingJapanese) {
                japanese.append(trimmedLine);
            }
        }

        String compactJapanese = compactWhitespace(japanese.toString());
        return compactJapanese.isBlank() ? compactWhitespace(section) : compactJapanese;
    }

    private boolean hasSpecificVietnameseExample(String section) {
        return section.contains("VI:")
                && !section.contains(FALLBACK_REAL_EXAMPLE_TRANSLATION);
    }

    private String chooseRealExampleTranslation(String dialogueTranslation, String extractedTranslation) {
        if (dialogueTranslation != null && !dialogueTranslation.isBlank()) {
            return dialogueTranslation;
        }
        return extractedTranslation;
    }

    public String extractDialogueTranslation(String response) {
        if (response == null || response.isBlank()) {
            return "";
        }

        StringBuilder translation = new StringBuilder();
        boolean readingTranslation = false;
        for (String line : response.replace("\r\n", "\n").split("\n")) {
            String trimmedLine = line.trim();
            if (DIALOGUE_TRANSLATION_HEADING.equals(trimmedLine) || "Ban dich doan hoi thoai:".equals(trimmedLine)) {
                readingTranslation = true;
                continue;
            }
            if (readingTranslation && isSectionHeading(trimmedLine)) {
                break;
            }
            if (readingTranslation) {
                if (!translation.isEmpty()) {
                    translation.append("\n");
                }
                translation.append(line.trim());
            }
        }

        return translation.toString().trim();
    }

    private String removeRealExampleForPrompt(String response, String originalPrompt) {
        List<String> keptLines = new ArrayList<>();
        List<String> currentRealExampleLines = null;
        String promptKey = compactWhitespace(originalPrompt);

        for (String line : response.replace("\r\n", "\n").split("\n", -1)) {
            String trimmedLine = line.trim();
            if (REAL_EXAMPLE_HEADING.equals(trimmedLine)) {
                appendRealExampleIfDifferentPrompt(keptLines, currentRealExampleLines, promptKey);
                currentRealExampleLines = new ArrayList<>();
                currentRealExampleLines.add(line);
                continue;
            }

            if (currentRealExampleLines != null && isSectionHeading(trimmedLine)) {
                appendRealExampleIfDifferentPrompt(keptLines, currentRealExampleLines, promptKey);
                currentRealExampleLines = null;
            }

            if (currentRealExampleLines == null) {
                keptLines.add(line);
            } else {
                currentRealExampleLines.add(line);
            }
        }
        appendRealExampleIfDifferentPrompt(keptLines, currentRealExampleLines, promptKey);

        return String.join("\n", keptLines).stripTrailing();
    }

    private void appendRealExampleIfDifferentPrompt(List<String> keptLines, List<String> sectionLines, String promptKey) {
        if (sectionLines == null || sectionLines.isEmpty()) {
            return;
        }
        String section = String.join("\n", sectionLines);
        if (!extractJapaneseExampleKey(section).equals(promptKey)) {
            if (!keptLines.isEmpty() && !keptLines.get(keptLines.size() - 1).isBlank()) {
                keptLines.add("");
            }
            keptLines.addAll(sectionLines);
        }
    }

    public int saveRealExamplesForContainedEntries(String originalPrompt, String realExampleVi) {
        String trimmedPrompt = originalPrompt == null ? "" : originalPrompt.trim();
        if (trimmedPrompt.isBlank()) {
            return 0;
        }

        String normalizedOriginalPrompt = normalizePrompt(trimmedPrompt);
        int affectedCount = 0;
        for (JapaneseEntry entry : entryRepository.findAll()) {
            String term = entry.getOriginalPrompt();
            if (term == null || term.isBlank()) {
                continue;
            }

            String trimmedTerm = term.trim();
            String normalizedTerm = normalizePrompt(trimmedTerm);
            if (trimmedTerm.length() < 2
                    || shouldExtractTerms(trimmedTerm)
                    || normalizedTerm.equals(normalizedOriginalPrompt)
                    || !trimmedPrompt.contains(trimmedTerm)) {
                continue;
            }

            Optional<JapaneseEntry> currentVersionEntry = entryRepository.findByNormalizedPrompt(normalizedTerm);
            JapaneseEntry targetEntry = currentVersionEntry.orElse(entry);
            String updatedResponse = appendRealExample(
                    normalizeModelExampleHeading(targetEntry.getResponse()),
                    trimmedPrompt,
                    realExampleVi
            );
            if (currentVersionEntry.isPresent()) {
                if (!updatedResponse.equals(targetEntry.getResponse())) {
                    targetEntry.updateResponse(updatedResponse);
                    entryRepository.save(targetEntry);
                    affectedCount++;
                }
            } else {
                entryRepository.save(new JapaneseEntry(
                        entry.getProvider(),
                        trimmedTerm,
                        normalizedTerm,
                        updatedResponse
                ));
                affectedCount++;
            }
        }

        return affectedCount;
    }
}
