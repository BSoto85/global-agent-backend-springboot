package com.globalagent.service;

import com.globalagent.model.entity.CaseFile;
import com.globalagent.model.entity.QuestionOlder;
import com.globalagent.model.entity.QuestionYounger;
import com.globalagent.repository.CaseFileRepository;
import com.globalagent.repository.QuestionOlderRepository;
import com.globalagent.repository.QuestionYoungerRepository;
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
class AiQuestionServiceTest {

    private static final String API_URL = "https://api.anthropic.com/v1/messages";

    @Mock
    private CaseFileRepository caseFileRepository;

    @Mock
    private QuestionYoungerRepository youngerRepository;

    @Mock
    private QuestionOlderRepository olderRepository;

    @Mock
    private RestTemplate restTemplate;

    private AiQuestionService service;

    @BeforeEach
    void setUp() {
        service = new AiQuestionService(caseFileRepository, youngerRepository, olderRepository);
        ReflectionTestUtils.setField(service, "restTemplate", restTemplate);
        ReflectionTestUtils.setField(service, "anthropicApiKey", "test-key");
    }

    private ResponseEntity<Map> responseWithText(String text) {
        Map<String, Object> body = Map.of("content", List.of(Map.of("type", "text", "text", text)));
        return new ResponseEntity<>(body, HttpStatus.OK);
    }

    @Test
    void storesValidQuestionsAndSkipsMalformedOnes() {
        String json = """
                {
                  "questionsForYounger": [
                    {"question": "q1", "answers": ["a", "b", "c", "d"]},
                    {"question": "too-few-answers", "answers": ["x", "y"]},
                    {"question": "no-answers-field"}
                  ],
                  "questionsForOlder": [
                    {"question": "o1", "answers": ["a", "b", "c", "d"]},
                    {"question": "bad-old-answers"}
                  ]
                }
                """;
        CaseFile caseFile = CaseFile.builder().id(1L).articleId(5).build();
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseWithText(json));
        when(caseFileRepository.findByArticleId(5)).thenReturn(Optional.of(caseFile));

        AiQuestionService.QuestionResult result = service.generateAndStoreQuestions("young", "old", 5);

        assertThat(result.articleId()).isEqualTo(5);
        assertThat(result.youngerCount()).isEqualTo(1);
        assertThat(result.olderCount()).isEqualTo(1);

        verify(youngerRepository).save(any(QuestionYounger.class));
        verify(olderRepository).save(any(QuestionOlder.class));
    }

    @Test
    void clearsExistingQuestionsBeforeStoringNewSet() {
        String json = """
                {"questionsForYounger": [{"question": "q1", "answers": ["a", "b", "c", "d"]}]}
                """;
        CaseFile caseFile = CaseFile.builder().id(7L).articleId(5).build();
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseWithText(json));
        when(caseFileRepository.findByArticleId(5)).thenReturn(Optional.of(caseFile));

        service.generateAndStoreQuestions("young", "old", 5);

        verify(youngerRepository).deleteByCaseFileId(7L);
        verify(olderRepository).deleteByCaseFileId(7L);
    }

    @Test
    void handlesResponseWithoutQuestionKeys() {
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseWithText("{}"));
        when(caseFileRepository.findByArticleId(5)).thenReturn(Optional.of(CaseFile.builder().id(1L).build()));

        AiQuestionService.QuestionResult result = service.generateAndStoreQuestions("young", "old", 5);

        assertThat(result.youngerCount()).isZero();
        assertThat(result.olderCount()).isZero();
        verify(youngerRepository, never()).save(any());
        verify(olderRepository, never()).save(any());
    }

    @Test
    void handlesNonArrayQuestionValues() {
        String json = """
                {"questionsForYounger": {"not": "an array"}, "questionsForOlder": [1, 2]}
                """;
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseWithText(json));
        when(caseFileRepository.findByArticleId(5)).thenReturn(Optional.of(CaseFile.builder().id(1L).build()));

        AiQuestionService.QuestionResult result = service.generateAndStoreQuestions("young", "old", 5);

        assertThat(result.youngerCount()).isZero();
        assertThat(result.olderCount()).isZero();
    }

    @Test
    void failsWhenCaseFileMissing() {
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseWithText("{}"));
        when(caseFileRepository.findByArticleId(5)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.generateAndStoreQuestions("young", "old", 5))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Case file not found");
    }

    @Test
    void failsOnUnparseableJson() {
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseWithText("definitely not json"));

        assertThatThrownBy(() -> service.generateAndStoreQuestions("young", "old", 5))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to parse Claude response");
    }

    @Test
    void failsOnEmptyBody() {
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));

        assertThatThrownBy(() -> service.generateAndStoreQuestions("young", "old", 5))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Questions failed for article 5");
    }

    @Test
    void handlesOlderQuestionsAsObject() {
        String json = """
                {"questionsForYounger": [{"question": "q1", "answers": ["a", "b", "c", "d"]}],
                 "questionsForOlder": {"not": "an array"}}
                """;
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseWithText(json));
        when(caseFileRepository.findByArticleId(5)).thenReturn(Optional.of(CaseFile.builder().id(1L).build()));

        AiQuestionService.QuestionResult result = service.generateAndStoreQuestions("young", "old", 5);

        assertThat(result.youngerCount()).isEqualTo(1);
        assertThat(result.olderCount()).isZero();
    }

    @Test
    void skipsOlderQuestionsWithTooFewAnswers() {
        String json = """
                {"questionsForOlder": [{"question": "few", "answers": ["x", "y"]}]}
                """;
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseWithText(json));
        when(caseFileRepository.findByArticleId(5)).thenReturn(Optional.of(CaseFile.builder().id(1L).build()));

        AiQuestionService.QuestionResult result = service.generateAndStoreQuestions("young", "old", 5);

        assertThat(result.olderCount()).isZero();
        verify(olderRepository, never()).save(any());
    }

    @Test
    void failsWhenNoTextBlock() {
        Map<String, Object> body = Map.of("content", List.of(Map.of("type", "image")));
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(new ResponseEntity<>(body, HttpStatus.OK));

        assertThatThrownBy(() -> service.generateAndStoreQuestions("young", "old", 5))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Questions failed");
    }

    @Test
    void failsWhenHttpCallFails() {
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(Map.class)))
                .thenThrow(new RuntimeException("timeout"));

        assertThatThrownBy(() -> service.generateAndStoreQuestions("young", "old", 9))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("timeout");
    }
}