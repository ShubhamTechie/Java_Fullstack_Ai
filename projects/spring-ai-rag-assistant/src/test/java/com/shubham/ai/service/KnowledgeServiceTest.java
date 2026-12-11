package com.shubham.ai.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeServiceTest {

    @Mock
    private VectorStore vectorStore;

    @Mock
    private ChatClient.Builder chatClientBuilder;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private ChatClient chatClient;

    private KnowledgeService knowledgeService;

    @BeforeEach
    void setUp() {
        when(chatClientBuilder.build()).thenReturn(chatClient);
        knowledgeService = new KnowledgeService(vectorStore, chatClientBuilder);
    }

    @Test
    void ingestSplitsLongContentAndPreservesSourceMetadata() {
        String content = "a".repeat(2_100);

        int chunksCreated = knowledgeService.ingest("banking-guide.txt", content);

        assertEquals(3, chunksCreated);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Document>> documentsCaptor =
                ArgumentCaptor.forClass(List.class);
        verify(vectorStore).add(documentsCaptor.capture());

        List<Document> documents = documentsCaptor.getValue();
        assertEquals(3, documents.size());
        assertEquals("banking-guide.txt",
                documents.get(0).getMetadata().get("source"));
        assertEquals(0, documents.get(0).getMetadata().get("chunk"));
        assertEquals(1, documents.get(1).getMetadata().get("chunk"));
        assertEquals(2, documents.get(2).getMetadata().get("chunk"));
        assertEquals(1_000, documents.get(0).getText().length());
        assertEquals(1_000, documents.get(1).getText().length());
        assertEquals(400, documents.get(2).getText().length());
    }

    @Test
    void askReturnsSafeFallbackWhenNoRelevantDocumentsExist() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of());

        var response = knowledgeService.ask("What is a savings account?");

        assertFalse(response.answer().isBlank());
        assertEquals(List.of(), response.sources());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void askUsesRetrievedContextAndReturnsSourceLabels() {
        Document retrieved = new Document(
                "A savings account is a deposit account that earns interest.",
                Map.of("source", "banking-faq.txt", "chunk", 0));
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(retrieved));
        when(chatClient.prompt()
                .system(any(String.class))
                .user(any(Consumer.class))
                .call()
                .content())
                .thenReturn("A savings account is a deposit account that earns interest.");

        var response = knowledgeService.ask("What is a savings account?");

        assertEquals(
                "A savings account is a deposit account that earns interest.",
                response.answer());
        assertEquals(List.of("banking-faq.txt"), response.sources());
    }

}
