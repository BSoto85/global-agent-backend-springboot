package com.globalagent.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.auth.FirebaseToken;
import com.globalagent.exception.GlobalExceptionHandler;
import com.globalagent.model.dto.CompleteRequest;
import com.globalagent.model.dto.CompletionResultDto;
import com.globalagent.model.dto.LeaderboardEntry;
import com.globalagent.model.dto.StatsDto;
import com.globalagent.model.dto.StreakDto;
import com.globalagent.model.dto.UpdateStatsRequest;
import com.globalagent.service.ProgressService;
import com.globalagent.service.StatsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class StatsControllerTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Mock
    private StatsService statsService;

    @Mock
    private ProgressService progressService;

    @InjectMocks
    private StatsController controller;

    private MockMvc mockMvc() {
        return MockMvcBuilders.standaloneSetup(controller).build();
    }

    private MockMvc mockMvcWithAdvice() {
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void leaderboardReturnsEntries() throws Exception {
        when(statsService.getLeaderboard())
                .thenReturn(List.of(LeaderboardEntry.builder().userId(1L).firstName("Ada").xp(10).build()));

        mockMvc().perform(get("/api/stats/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].firstName").value("Ada"));
    }

    @Test
    void getStatsByUserIdReturnsStats() throws Exception {
        when(statsService.getStatsByUserId(1L)).thenReturn(StatsDto.builder().id(2L).xp(10).build());

        mockMvc().perform(get("/api/stats/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xp").value(10));
    }

    @Test
    void updateStatsReturnsStats() throws Exception {
        when(statsService.updateStats(eq(1L), any(UpdateStatsRequest.class)))
                .thenReturn(StatsDto.builder().id(2L).xp(15).build());

        mockMvc().perform(put("/api/stats/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MAPPER.writeValueAsString(UpdateStatsRequest.builder().xp(5).build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xp").value(15));
    }

    @Test
    void completeCaseRecordsCompletionForTheTokenUser() throws Exception {
        FirebaseToken token = mock(FirebaseToken.class);
        when(token.getUid()).thenReturn("u1");
        when(progressService.recordCompletion(eq("u1"), any(CompleteRequest.class)))
                .thenReturn(CompletionResultDto.builder()
                        .xpAwarded(125)
                        .practice(false)
                        .currentStreak(1)
                        .bestStreak(1)
                        .stats(StatsDto.builder().id(2L).xp(135).build())
                        .build());

        mockMvc().perform(post("/api/stats/complete")
                        .requestAttr("firebaseUser", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MAPPER.writeValueAsString(
                                CompleteRequest.builder().articleId(5).score(4).totalQuestions(4).build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xpAwarded").value(125))
                .andExpect(jsonPath("$.practice").value(false))
                .andExpect(jsonPath("$.stats.xp").value(135));
    }

    @Test
    void completeCaseRejectsRequestWithoutToken() throws Exception {
        mockMvcWithAdvice().perform(post("/api/stats/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MAPPER.writeValueAsString(
                                CompleteRequest.builder().articleId(5).score(4).totalQuestions(4).build())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void weeklyLeaderboardReturnsEntries() throws Exception {
        when(progressService.weeklyLeaderboard())
                .thenReturn(List.of(LeaderboardEntry.builder().userId(1L).firstName("Ada").xp(50).build()));

        mockMvc().perform(get("/api/stats/leaderboard/weekly"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].xp").value(50));
    }

    @Test
    void streakReturnsStreaksForTheTokenUser() throws Exception {
        FirebaseToken token = mock(FirebaseToken.class);
        when(token.getUid()).thenReturn("u1");
        when(progressService.streak("u1"))
                .thenReturn(StreakDto.builder().currentStreak(3).bestStreak(5).build());

        mockMvc().perform(get("/api/stats/streak").requestAttr("firebaseUser", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(3))
                .andExpect(jsonPath("$.bestStreak").value(5));
    }

    @Test
    void streakRejectsRequestWithoutToken() throws Exception {
        mockMvcWithAdvice().perform(get("/api/stats/streak"))
                .andExpect(status().isUnauthorized());
    }
}