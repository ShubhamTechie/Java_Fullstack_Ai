package com.shubham.ai.api;

import com.shubham.ai.service.KnowledgeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/knowledge")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @PostMapping("/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public IngestResponse ingest(@Valid @RequestBody IngestRequest request) {
        int chunks = knowledgeService.ingest(request.title(), request.content());
        return new IngestResponse(request.title(), chunks, "Document indexed");
    }

    @PostMapping("/ask")
    public AnswerResponse ask(@Valid @RequestBody AskRequest request) {
        return knowledgeService.ask(request.question());
    }

    public record IngestRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 100_000) String content) {}

    public record AskRequest(@NotBlank @Size(max = 4_000) String question) {}

    public record IngestResponse(String title, int chunksCreated, String status) {}

    public record AnswerResponse(String answer, List<String> sources) {}
}
