package com.globalagent.service;

import com.globalagent.model.entity.CaseFile;
import com.globalagent.repository.CaseFileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiSummaryServiceTest {

    private static final String API_URL = "https://api.anthropic.com/v1/messages";

    @Mock
    private CaseFileRepository caseFileRepository;

    @Mock
    private RestTemplate restTemplate;

    private AiSummaryService service;

    @BeforeEach
    void setUp() {
        service = new AiSummaryService(caseFileRepository);
        ReflectionTestUtils.setField(service, "restTemplate", restTemplate);
        ReflectionTestUtils.setField(service, "anthropicApiKey", "test-key");
    }

    private ResponseEntity<Map> responseWithText(String text) {
        Map<String, Object> body = Map.of("content", List.of(Map.of("type", "text", "text", text)));
        return new ResponseEntity<>(body, HttpStatus.OK);
    }

    @Test
    void generateSummaryCleansMarkdownAndStoresOnCaseFile() {
        CaseFile caseFile = CaseFile.builder().id(1L).articleId(5).build();
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseWithText("```json\n{\"a\": 1}\n```"));
        when(caseFileRepository.findByArticleId(5)).thenReturn(Optional.of(caseFile));

        AiSummaryService.SummaryResult result = service.generateSummary("article", 5);

        assertThat(result.youngerSummary()).isEqualTo("{\"a\": 1}");
        assertThat(result.olderSummary()).isEqualTo("{\"a\": 1}");
        assertThat(result.articleId()).isEqualTo(5);
        assertThat(caseFile.getSummaryYoung()).isEqualTo("{\"a\": 1}");
        assertThat(caseFile.getSummaryOld()).isEqualTo("{\"a\": 1}");
        verify(caseFileRepository).save(caseFile);
    }

    @Test
    void generateSummarySkipsSaveWhenNoCaseFile() {
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseWithText("plain summary"));
        when(caseFileRepository.findByArticleId(5)).thenReturn(Optional.empty());

        AiSummaryService.SummaryResult result = service.generateSummary("article", 5);

        assertThat(result.youngerSummary()).isEqualTo("plain summary");
        verify(caseFileRepository, never()).save(any(CaseFile.class));
    }

    @Test
    void generateSummaryFailsOnEmptyBody() {
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));

        assertThatThrownBy(() -> service.generateSummary("article", 5))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Summary failed for article 5");
    }

    @Test
    void generateSummaryFailsWhenNoTextBlock() {
        Map<String, Object> body = Map.of("content", List.of(Map.of("type", "image")));
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(new ResponseEntity<>(body, HttpStatus.OK));

        assertThatThrownBy(() -> service.generateSummary("article", 5))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Summary failed");
    }

    @Test
    void generateSummaryFailsWhenHttpCallFails() {
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(Map.class)))
                .thenThrow(new RuntimeException("connection refused"));

        assertThatThrownBy(() -> service.generateSummary("article", 7))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("connection refused");
    }
}