package com.globalagent.config;

import com.globalagent.service.NewsPipelineService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NewsSchedulerTest {

    @Mock
    private NewsPipelineService newsPipelineService;

    @InjectMocks
    private NewsScheduler scheduler;

    @Test
    void runsPipelineOnSchedule() {
        when(newsPipelineService.runPipeline()).thenReturn("Added 9 articles");

        scheduler.dailyNewsPipeline();

        verify(newsPipelineService).runPipeline();
    }

    @Test
    void swallowsPipelineFailure() {
        when(newsPipelineService.runPipeline()).thenThrow(new RuntimeException("news api down"));

        scheduler.dailyNewsPipeline();

        verify(newsPipelineService).runPipeline();
    }
}