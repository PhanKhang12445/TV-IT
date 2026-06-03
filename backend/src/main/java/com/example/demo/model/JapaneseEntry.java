package com.example.demo.model;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "japanese_entries",
        uniqueConstraints = @UniqueConstraint(name = "uk_japanese_entries_normalized_prompt", columnNames = "normalized_prompt")
)
public class JapaneseEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String provider;

    @Column(name = "original_prompt", columnDefinition = "TEXT", nullable = false)
    private String originalPrompt;

    @Column(name = "normalized_prompt", columnDefinition = "TEXT", nullable = false)
    private String normalizedPrompt;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String response;

    private String category;

    private String source;

    private Long hitCount;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    public JapaneseEntry() {
    }

    public JapaneseEntry(String provider, String originalPrompt, String normalizedPrompt, String response) {
        this.provider = provider;
        this.originalPrompt = originalPrompt;
        this.normalizedPrompt = normalizedPrompt;
        this.response = response;
        this.category = "IT_COMPANY_JAPANESE";
        this.source = "AI";
        this.hitCount = 0L;
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getProvider() {
        return provider;
    }

    public String getOriginalPrompt() {
        return originalPrompt;
    }

    public String getNormalizedPrompt() {
        return normalizedPrompt;
    }

    public String getResponse() {
        return response;
    }

    public String getCategory() {
        return category;
    }

    public String getSource() {
        return source;
    }

    public Long getHitCount() {
        return hitCount;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void recordHit() {
        this.hitCount = this.hitCount == null ? 1L : this.hitCount + 1L;
        this.updatedAt = OffsetDateTime.now();
    }

    public void updateResponse(String response) {
        this.response = response;
        this.updatedAt = OffsetDateTime.now();
    }
}
