package com.example.ragspringapp.controller;

import com.example.ragspringapp.service.RagIngestionService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/rag")
public class RagController {

    private final ChatClient chatClient;
    private final RagIngestionService ingestionService;

    public RagController(ChatClient.Builder chatClientBuilder, VectorStore vectorStore, RagIngestionService ingestionService) {
        this.ingestionService = ingestionService;
        this.chatClient = chatClientBuilder
                .defaultAdvisors(QuestionAnswerAdvisor.builder(vectorStore).build())
                .build();
    }
    @PostMapping("/upload")
    public ResponseEntity<String> uploadKnowledgeSource(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty() || !file.getContentType().equalsIgnoreCase("application/pdf")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Upload failed: Please provide a valid, non-empty PDF file format asset.");
        }
        try {
            InputStreamResource memoryResource = new InputStreamResource(file.getInputStream());
            ingestionService.processPdfKnowledgeBase(memoryResource);
            return ResponseEntity.ok("File accepted. Data generated and synchronized into vector store.");
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Internal parsing failure occurrence: " + ex.getMessage());
        }
    }
    @GetMapping("/ask")
    public String askContextualQuestion(@RequestParam(value = "message") String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }
}

