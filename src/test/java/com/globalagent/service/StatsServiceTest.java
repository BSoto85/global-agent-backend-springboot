package com.globalagent.service;

import com.globalagent.exception.ResourceNotFoundException;
import com.globalagent.model.dto.LeaderboardEntry;
import com.globalagent.model.dto.StatsDto;
import com.globalagent.model.dto.UpdateStatsRequest;
import com.globalagent.model.entity.Stats;
import com.globalagent.model.entity.User;
import com.globalagent.repository.StatsRepository;
import com.globalagent.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock
    private StatsRepository statsRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private StatsService statsService;

    @Test
    void getLeaderboardMapsEntries() {
        Stats stats = Stats.builder()
                .id(1L)
                .xp(50)
                .user(User.builder().id(2L).firstName("Ada").lastName("L").photo("p.png").build())
                .build();
        when(statsRepository.findAllWithUsersOrderByXpDesc()).thenReturn(List.of(stats));

        List<LeaderboardEntry> entries = statsService.getLeaderboard();

        assertThat(entries).hasSize(1);
        assertThat(entries.get(0).getFirstName()).isEqualTo("Ada");
        assertThat(entries.get(0).getXp()).isEqualTo(50);
    }

    @Test
    void getStatsByUserIdReturnsDto() {
        Stats stats = Stats.builder().id(3L).xp(10).build();
        when(statsRepository.findByUserId(4L)).thenReturn(Optional.of(stats));

        StatsDto dto = statsService.getStatsByUserId(4L);

        assertThat(dto.getXp()).isEqualTo(10);
    }

    @Test
    void getStatsByUserIdThrowsWhenMissing() {
        when(statsRepository.findByUserId(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> statsService.getStatsByUserId(404L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateStatsThrowsWhenMissing() {
        UpdateStatsRequest request = UpdateStatsRequest.builder().xp(5).build();
        when(statsRepository.findByUserId(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> statsService.updateStats(404L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateStatsIncrementsEveryProvidedField() {
        Stats stats = Stats.builder()
                .id(1L)
                .xp(10)
                .gamesPlayed(2)
                .questionsCorrect(3)
                .questionsWrong(4)
                .build();
        UpdateStatsRequest request = UpdateStatsRequest.builder()
                .xp(5)
                .gamesPlayed(1)
                .questionsCorrect(2)
                .questionsWrong(1)
                .build();
        when(statsRepository.findByUserId(1L)).thenReturn(Optional.of(stats));
        when(statsRepository.save(stats)).thenReturn(stats);

        StatsDto dto = statsService.updateStats(1L, request);

        assertThat(stats.getXp()).isEqualTo(15);
        assertThat(stats.getGamesPlayed()).isEqualTo(3);
        assertThat(stats.getQuestionsCorrect()).isEqualTo(5);
        assertThat(stats.getQuestionsWrong()).isEqualTo(5);
        assertThat(dto.getXp()).isEqualTo(15);
    }

    @Test
    void updateStatsLeavesEverythingUntouchedWhenRequestEmpty() {
        Stats stats = Stats.builder().id(2L).xp(10).gamesPlayed(2).questionsCorrect(3).questionsWrong(4).build();
        UpdateStatsRequest request = UpdateStatsRequest.builder().build();
        when(statsRepository.findByUserId(2L)).thenReturn(Optional.of(stats));
        when(statsRepository.save(stats)).thenReturn(stats);

        statsService.updateStats(2L, request);

        assertThat(stats.getXp()).isEqualTo(10);
        assertThat(stats.getGamesPlayed()).isEqualTo(2);
        assertThat(stats.getQuestionsCorrect()).isEqualTo(3);
        assertThat(stats.getQuestionsWrong()).isEqualTo(4);
    }
}