package com.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.model.PromptHistory;

public interface PromptHistoryRepository extends JpaRepository<PromptHistory, Long> {
}
