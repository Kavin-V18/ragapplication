package com.example.ragspringapp.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class RagIngestionService {

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;

    public RagIngestionService(VectorStore vectorStore, JdbcTemplate jdbcTemplate) {
        this.vectorStore = vectorStore;
        this.jdbcTemplate = jdbcTemplate;
    }
    public synchronized void processPdfKnowledgeBase(Resource pdfResource) {
        try {
            System.out.println(">>> Clearing old data chunks...");
            jdbcTemplate.execute("TRUNCATE TABLE vector_store CASCADE;");

            System.out.println(">>> Extracting structured text content from PDF...");
            TikaDocumentReader pdfReader = new TikaDocumentReader(pdfResource);
            List<Document> textDocuments = pdfReader.get();

            System.out.println(">>> Segmenting text content into discrete token chunks...");
            TokenTextSplitter textSplitter=TokenTextSplitter.builder()
                    .withChunkSize(800)
                    .withMinChunkSizeChars(350)
                    .build();
            List<Document> splitChunks = textSplitter.apply(textDocuments);

            System.out.println(">>> Computing embeddings and writing to PGVector...");
            vectorStore.accept(splitChunks);
            System.out.println(">>> Success! Knowledge base update complete.");

        } catch (Exception ex) {
            throw new RuntimeException("Ingestion processor halted due to error: " + ex.getMessage(), ex);
        }
    }
}

