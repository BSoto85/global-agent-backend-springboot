package com.globalagent.controller;

import com.globalagent.model.dto.QuestionDto;
import com.globalagent.model.entity.CaseFile;
import com.globalagent.service.QuestionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class QuestionControllerTest {

    @Mock
    private QuestionService questionService;

    @InjectMocks
    private QuestionController controller;

    private MockMvc mockMvc() {
        return MockMvcBuilders.standaloneSetup(controller).build();
    }

    private List<QuestionDto> questions() {
        return List.of(QuestionDto.builder().id(1L).question("q?").build());
    }

    @Test
    void allYoungerQuestions() throws Exception {
        when(questionService.getAllYoungerQuestions()).thenReturn(questions());

        mockMvc().perform(get("/api/younger_questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].question").value("q?"));
    }

    @Test
    void youngerQuestionsByArticle() throws Exception {
        when(questionService.getYoungerQuestionsByArticleId(5)).thenReturn(questions());

        mockMvc().perform(get("/api/younger_questions/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void allOlderQuestions() throws Exception {
        when(questionService.getAllOlderQuestions()).thenReturn(questions());

        mockMvc().perform(get("/api/older_questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].question").value("q?"));
    }

    @Test
    void olderQuestionsByCaseFile() throws Exception {
        when(questionService.getOlderQuestionsByCaseFileId(7L)).thenReturn(questions());

        mockMvc().perform(get("/api/older_questions/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void olderQuestionsByArticleWhenCaseFileExists() throws Exception {
        when(questionService.getCaseFileByArticleId(5))
                .thenReturn(Optional.of(CaseFile.builder().id(9L).build()));
        when(questionService.getOlderQuestionsByCaseFileId(9L)).thenReturn(questions());

        mockMvc().perform(get("/api/older_questions/by-article/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].question").value("q?"));
    }

    @Test
    void olderQuestionsByArticleReturnsEmptyWhenNoCaseFile() throws Exception {
        when(questionService.getCaseFileByArticleId(5)).thenReturn(Optional.empty());

        mockMvc().perform(get("/api/older_questions/by-article/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}