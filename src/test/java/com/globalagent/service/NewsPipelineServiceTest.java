package com.globalagent.service;

import com.globalagent.model.entity.CaseFile;
import com.globalagent.model.entity.Country;
import com.globalagent.repository.CaseFileRepository;
import com.globalagent.repository.CountryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NewsPipelineServiceTest {

    @Mock
    private CountryRepository countryRepository;

    @Mock
    private CaseFileRepository caseFileRepository;

    @Mock
    private WorldNewsService worldNewsService;

    @Mock
    private TranslationService translationService;

    @Mock
    private CaseFileService caseFileService;

    @Mock
    private AiSummaryService aiSummaryService;

    @Mock
    private AiQuestionService aiQuestionService;

    @InjectMocks
    private NewsPipelineService pipelineService;

    private Country country() {
        return Country.builder().id(1L).countryCode("ca").languageCode("en").name("Canada").build();
    }

    private WorldNewsService.ArticleResult article(int id) {
        return new WorldNewsService.ArticleResult(id, "content-" + id, "title-" + id);
    }

    private AiSummaryService.SummaryResult summary(int id) {
        return new AiSummaryService.SummaryResult("young-" + id, "old-" + id, id);
    }

    @Test
    void runPipelineFailsWithoutCountries() {
        when(countryRepository.findAll()).thenReturn(List.of());

        assertThatThrownBy(() -> pipelineService.runPipeline())
                .isInstanceOf(RuntimeException.class)
                .hasMessage("No countries found in database");
    }

    @Test
    void runPipelineFailsWithoutArticles() {
        when(countryRepository.findAll()).thenReturn(List.of(country()));
        when(worldNewsService.fetchAndStoreArticles(any(), any(), any())).thenReturn(List.of());

        assertThatThrownBy(() -> pipelineService.runPipeline())
                .isInstanceOf(RuntimeException.class)
                .hasMessage("No articles were added");
    }

    @Test
    void runPipelineReportsFullSuccess() {
        when(countryRepository.findAll()).thenReturn(List.of(country()));
        when(worldNewsService.fetchAndStoreArticles(any(), any(), any()))
                .thenReturn(List.of(article(1), article(2)));
        when(aiSummaryService.generateSummary(any(), any())).thenReturn(summary(1));
        when(aiQuestionService.generateAndStoreQuestions(any(), any(), any()))
                .thenReturn(new AiQuestionService.QuestionResult(1, 1, 1));

        String result = pipelineService.runPipeline();

        assertThat(result).isEqualTo("Added 2 articles, 2 summaries, 2 question sets");
    }

    @Test
    void runPipelineCountsPartialFailures() {
        when(countryRepository.findAll()).thenReturn(List.of(country()));
        when(worldNewsService.fetchAndStoreArticles(any(), any(), any()))
                .thenReturn(List.of(article(1), article(2)));
        when(aiSummaryService.generateSummary(any(), eq(1)))
                .thenThrow(new RuntimeException("summary boom"))
                .thenReturn(summary(1));
        when(aiSummaryService.generateSummary(any(), eq(2))).thenReturn(summary(2));
        when(aiQuestionService.generateAndStoreQuestions(any(), any(), eq(1)))
                .thenThrow(new RuntimeException("questions boom"));
        when(aiQuestionService.generateAndStoreQuestions(any(), any(), eq(2)))
                .thenReturn(new AiQuestionService.QuestionResult(2, 1, 1));

        String result = pipelineService.runPipeline();

        assertThat(result).isEqualTo("Added 2 articles, 1 summaries, 1 question sets");
    }

    @Test
    void regenerateHandlesSuccessAndFailureInBothLoops() {
        CaseFile missingSummary1 = CaseFile.builder().id(1L).articleId(1).articleContent("c1").build();
        CaseFile missingSummary2 = CaseFile.builder().id(2L).articleId(2).articleContent("c2").build();
        CaseFile missingQuestions = CaseFile.builder()
                .id(3L).articleId(3).articleContent("c3")
                .summaryYoung("y").summaryOld("o").build();

        when(caseFileRepository.findBySummaryYoungIsNull()).thenReturn(List.of(missingSummary1, missingSummary2));
        when(caseFileRepository.findBySummaryYoungIsNotNullAndYoungerQuestionsEmpty())
                .thenReturn(List.of(missingQuestions));
        when(aiSummaryService.generateSummary(any(), eq(1))).thenReturn(summary(1));
        when(aiSummaryService.generateSummary(any(), eq(2))).thenThrow(new RuntimeException("summary boom"));
        when(aiQuestionService.generateAndStoreQuestions(any(), any(), eq(1)))
                .thenReturn(new AiQuestionService.QuestionResult(1, 1, 1));
        when(aiQuestionService.generateAndStoreQuestions(any(), any(), eq(3)))
                .thenReturn(new AiQuestionService.QuestionResult(3, 1, 1));

        String result = pipelineService.regenerateAiForExisting();

        assertThat(result).contains("Processed 3 articles");
        assertThat(result).contains("1 summaries");
        assertThat(result).contains("2 question sets");
        assertThat(result).contains("Article 2: summary boom");
    }

    @Test
    void regenerateRecordsQuestionLoopFailure() {
        CaseFile missingQuestions = CaseFile.builder()
                .id(4L).articleId(4).summaryYoung("y").summaryOld("o").build();

        when(caseFileRepository.findBySummaryYoungIsNull()).thenReturn(List.of());
        when(caseFileRepository.findBySummaryYoungIsNotNullAndYoungerQuestionsEmpty())
                .thenReturn(List.of(missingQuestions));
        when(aiQuestionService.generateAndStoreQuestions(any(), any(), eq(4)))
                .thenThrow(new RuntimeException("questions boom"));

        String result = pipelineService.regenerateAiForExisting();

        assertThat(result).contains("Article 4: questions boom");
        verify(aiQuestionService).generateAndStoreQuestions("y", "o", 4);
    }

    @Test
    void cleanupStripsMarkdownFromBothSummaries() {
        CaseFile dirty = CaseFile.builder()
                .id(1L)
                .summaryYoung("```json\nyoung\n```")
                .summaryOld("```old```")
                .build();
        CaseFile partial = CaseFile.builder().id(2L).summaryOld("```old```").build();
        CaseFile clean = CaseFile.builder().id(3L).summaryYoung("plain").summaryOld("text").build();
        when(caseFileRepository.findAll()).thenReturn(List.of(dirty, partial, clean));

        String result = pipelineService.cleanupMarkdownInSummaries();

        assertThat(result).isEqualTo("Cleaned 2 summaries");
        assertThat(dirty.getSummaryYoung()).isEqualTo("young");
        assertThat(dirty.getSummaryOld()).isEqualTo("old");
        assertThat(partial.getSummaryOld()).isEqualTo("old");
        assertThat(clean.getSummaryYoung()).isEqualTo("plain");
        verify(caseFileRepository, org.mockito.Mockito.times(2)).save(any(CaseFile.class));
    }

    @Test
    void cleanupSkipsFilesWithoutMarkdown() {
        CaseFile clean = CaseFile.builder().id(1L).summaryYoung("plain").build();
        when(caseFileRepository.findAll()).thenReturn(List.of(clean));

        String result = pipelineService.cleanupMarkdownInSummaries();

        assertThat(result).isEqualTo("Cleaned 0 summaries");
        verify(caseFileRepository, never()).save(any(CaseFile.class));
    }
}