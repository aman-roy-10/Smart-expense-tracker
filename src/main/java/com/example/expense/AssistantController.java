package com.example.expense;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AssistantController {

    public record AskRequest(String question) {}

    private final AssistantService assistant;
    private final RagService rag;

    public AssistantController(AssistantService assistant, RagService rag) { this.assistant = assistant; this.rag = rag; }

    @PostMapping("/assistant/ask")
    public ResponseEntity<?> ask(@RequestHeader(value = "X-User-Id", defaultValue = "1") int userId,
                                 @RequestBody AskRequest req) {
        if (req.question() == null || req.question().isBlank())
            return ResponseEntity.badRequest().body(Map.of("error", "Type a question first."));
        try {
            return ResponseEntity.ok(assistant.ask(userId, req.question()));
        } catch (Exception e) {
            return ResponseEntity.status(502).body(Map.of("error", "The AI service failed: " + e.getMessage()));
        }
    }

    /** Upload a .txt/.md file (receipt text, budget rules, notes). */
    @PostMapping("/documents")
    public ResponseEntity<?> upload(@RequestHeader(value = "X-User-Id", defaultValue = "1") int userId,
                                    @RequestParam("file") MultipartFile file) {
        try {
            String text = new String(file.getBytes(), StandardCharsets.UTF_8);
            if (text.isBlank()) return ResponseEntity.badRequest().body(Map.of("error", "The file is empty."));
            int chunks = rag.ingest(userId, file.getOriginalFilename(), text);
            return ResponseEntity.ok(Map.of("status", "indexed", "chunks", chunks));
        } catch (Exception e) {
            return ResponseEntity.status(502).body(Map.of("error", "Indexing failed: " + e.getMessage()));
        }
    }
}
