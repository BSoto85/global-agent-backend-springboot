package com.globalagent.controller;

import com.globalagent.model.dto.CaseFileDto;
import com.globalagent.service.CaseFileService;
import com.globalagent.service.NewsPipelineService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CaseFileControllerTest {

    @Mock
    private CaseFileService caseFileService;

    @Mock
    private NewsPipelineService newsPipelineService;

    @InjectMocks
    private CaseFileController controller;

    private MockMvc mockMvc() {
        return MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void worldNewsTriggerReturnsPipelineMessage() throws Exception {
        when(newsPipelineService.runPipeline()).thenReturn("Added 9 articles");

        mockMvc().perform(get("/api/case_files/world_news"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Added 9 articles"));
    }

    @Test
    void regenerateAiReturnsMessage() throws Exception {
        when(newsPipelineService.regenerateAiForExisting()).thenReturn("Processed 3 articles");

        mockMvc().perform(get("/api/case_files/regenerate-ai"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Processed 3 articles"));
    }

    @Test
    void cleanupSummariesReturnsMessage() throws Exception {
        when(newsPipelineService.cleanupMarkdownInSummaries()).thenReturn("Cleaned 2 summaries");

        mockMvc().perform(get("/api/case_files/cleanup-summaries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Cleaned 2 summaries"));
    }

    @Test
    void getCaseFilesByCountryReturnsList() throws Exception {
        when(caseFileService.getCaseFilesByCountry(1L))
                .thenReturn(List.of(CaseFileDto.builder().id(5L).articleId(10).build()));

        mockMvc().perform(get("/api/case_files/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].articleId").value(10));
    }
}