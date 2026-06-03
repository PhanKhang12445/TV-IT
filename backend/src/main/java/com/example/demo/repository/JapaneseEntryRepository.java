package com.example.demo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.model.JapaneseEntry;

public interface JapaneseEntryRepository extends JpaRepository<JapaneseEntry, Long> {
    Optional<JapaneseEntry> findByNormalizedPrompt(String normalizedPrompt);

    List<JapaneseEntry> findByNormalizedPromptStartingWith(String normalizedPromptPrefix);
}
