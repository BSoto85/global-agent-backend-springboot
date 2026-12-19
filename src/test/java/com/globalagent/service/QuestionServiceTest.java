package com.globalagent.service;

import com.globalagent.model.dto.QuestionDto;
import com.globalagent.model.entity.CaseFile;
import com.globalagent.model.entity.QuestionOlder;
import com.globalagent.model.entity.QuestionYounger;
import com.globalagent.repository.CaseFileRepository;
import com.globalagent.repository.QuestionOlderRepository;
import com.globalagent.repository.QuestionYoungerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

    @Mock
    private CaseFileRepository caseFileRepository;

    @Mock
    private QuestionYoungerRepository youngerRepository;

    @Mock
    private QuestionOlderRepository olderRepository;

    @InjectMocks
    private QuestionService questionService;

    private QuestionYounger youngerQuestion() {
        return QuestionYounger.builder().id(1L).question("young?").build();
    }

    private QuestionOlder olderQuestion() {
        return QuestionOlder.builder().id(2L).question("older?").build();
    }

    @Test
    void getCaseFileByArticleIdDelegates() {
        CaseFile caseFile = CaseFile.builder().id(1L).articleId(5).build();
        when(caseFileRepository.findByArticleId(5)).thenReturn(Optional.of(caseFile));

        assertThat(questionService.getCaseFileByArticleId(5)).contains(caseFile);
    }

    @Test
    void getAllYoungerQuestionsMapsDtos() {
        when(youngerRepository.findAll()).thenReturn(List.of(youngerQuestion()));

        List<QuestionDto> dtos = questionService.getAllYoungerQuestions();

        assertThat(dtos).extracting(QuestionDto::getQuestion).containsExactly("young?");
    }

    @Test
    void getYoungerQuestionsByArticleIdMapsDtos() {
        when(youngerRepository.findByCaseFileArticleId(7)).thenReturn(List.of(youngerQuestion()));

        assertThat(questionService.getYoungerQuestionsByArticleId(7)).hasSize(1);
    }

    @Test
    void getYoungerQuestionsByCaseFileIdMapsDtos() {
        when(youngerRepository.findByCaseFileId(8L)).thenReturn(List.of(youngerQuestion()));

        assertThat(questionService.getYoungerQuestionsByCaseFileId(8L)).hasSize(1);
    }

    @Test
    void getAllOlderQuestionsMapsDtos() {
        when(olderRepository.findAll()).thenReturn(List.of(olderQuestion()));

        List<QuestionDto> dtos = questionService.getAllOlderQuestions();

        assertThat(dtos).extracting(QuestionDto::getQuestion).containsExactly("older?");
    }

    @Test
    void getOlderQuestionsByArticleIdMapsDtos() {
        when(olderRepository.findByCaseFileArticleId(9)).thenReturn(List.of(olderQuestion()));

        assertThat(questionService.getOlderQuestionsByArticleId(9)).hasSize(1);
    }

    @Test
    void getOlderQuestionsByCaseFileIdMapsDtos() {
        when(olderRepository.findByCaseFileId(10L)).thenReturn(List.of(olderQuestion()));

        assertThat(questionService.getOlderQuestionsByCaseFileId(10L)).hasSize(1);
    }
}