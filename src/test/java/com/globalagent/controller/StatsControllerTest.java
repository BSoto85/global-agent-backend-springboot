package com.globalagent.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.globalagent.model.dto.LeaderboardEntry;
import com.globalagent.model.dto.StatsDto;
import com.globalagent.model.dto.UpdateStatsRequest;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class StatsControllerTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Mock
    private StatsService statsService;

    @InjectMocks
    private StatsController controller;

    private MockMvc mockMvc() {
        return MockMvcBuilders.standaloneSetup(controller).build();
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
}