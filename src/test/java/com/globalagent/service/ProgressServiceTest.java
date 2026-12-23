package com.globalagent.service;

import com.globalagent.exception.ResourceNotFoundException;
import com.globalagent.model.dto.CompleteRequest;
import com.globalagent.model.dto.CompletionResultDto;
import com.globalagent.model.dto.LeaderboardEntry;
import com.globalagent.model.dto.StreakDto;
import com.globalagent.model.entity.CaseCompletion;
import com.globalagent.model.entity.Stats;
import com.globalagent.model.entity.User;
import com.globalagent.repository.CaseCompletionRepository;
import com.globalagent.repository.StatsRepository;
import com.globalagent.repository.UserRepository;
import com.globalagent.repository.WeeklyXpRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    @Mock
    private CaseCompletionRepository caseCompletionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StatsRepository statsRepository;

    @InjectMocks
    private ProgressService progressService;

    private User user() {
        return User.builder().id(7L).uid("u1").firstName("Ada").lastName("L").photo("p").build();
    }

    private Stats stats() {
        return Stats.builder()
                .id(2L)
                .xp(10)
                .gamesPlayed(1)
                .questionsCorrect(2)
                .questionsWrong(1)
                .user(user())
                .build();
    }

    private CaseCompletion completedOn(int dayOffset) {
        return CaseCompletion.builder()
                .id(1L)
                .user(user())
                .articleId(5)
                .xpAwarded(125)
                .completedAt(OffsetDateTime.now(ZoneOffset.UTC)
                        .minusDays(dayOffset)
                        .withHour(12).withMinute(0).withSecond(0).withNano(0))
                .build();
    }

    private CompleteRequest perfectRequest() {
        return CompleteRequest.builder().articleId(5).score(4).totalQuestions(4).build();
    }

    @Test
    void firstCompletionAwardsXpAndUpdatesStats() {
        Stats stats = stats();
        when(userRepository.findByUid("u1")).thenReturn(Optional.of(user()));
        when(statsRepository.findByUserId(7L)).thenReturn(Optional.of(stats));
        when(caseCompletionRepository.findByUserIdAndArticleId(7L, 5)).thenReturn(Optional.empty());
        when(caseCompletionRepository.save(any(CaseCompletion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(statsRepository.save(stats)).thenReturn(stats);
        when(caseCompletionRepository.findByUserIdOrderByCompletedAtAsc(7L))
                .thenReturn(List.of(completedOn(0)));

        CompletionResultDto result = progressService.recordCompletion("u1", perfectRequest());

        assertThat(result.getXpAwarded()).isEqualTo(125);
        assertThat(result.isPractice()).isFalse();
        assertThat(result.getCurrentStreak()).isEqualTo(1);
        assertThat(result.getBestStreak()).isEqualTo(1);
        assertThat(result.getStats().getXp()).isEqualTo(135);
        assertThat(stats.getGamesPlayed()).isEqualTo(2);
        assertThat(stats.getQuestionsCorrect()).isEqualTo(6);
        assertThat(stats.getQuestionsWrong()).isEqualTo(1);
    }

    @Test
    void replayOfCompletedCaseIsPracticeAndAwardsNothing() {
        Stats stats = stats();
        when(userRepository.findByUid("u1")).thenReturn(Optional.of(user()));
        when(statsRepository.findByUserId(7L)).thenReturn(Optional.of(stats));
        when(caseCompletionRepository.findByUserIdAndArticleId(7L, 5))
                .thenReturn(Optional.of(completedOn(1)));
        when(caseCompletionRepository.findByUserIdOrderByCompletedAtAsc(7L))
                .thenReturn(List.of(completedOn(1), completedOn(0)));

        CompletionResultDto result = progressService.recordCompletion("u1", perfectRequest());

        assertThat(result.getXpAwarded()).isZero();
        assertThat(result.isPractice()).isTrue();
        assertThat(result.getCurrentStreak()).isEqualTo(2);
        assertThat(stats.getXp()).isEqualTo(10);
        verify(caseCompletionRepository, never()).save(any(CaseCompletion.class));
        verify(statsRepository, never()).save(any(Stats.class));
    }

    @Test
    void recordCompletionFailsWhenUserMissing() {
        when(userRepository.findByUid("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> progressService.recordCompletion("ghost", perfectRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void recordCompletionFailsWhenStatsMissing() {
        when(userRepository.findByUid("u1")).thenReturn(Optional.of(user()));
        when(statsRepository.findByUserId(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> progressService.recordCompletion("u1", perfectRequest()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("7");
    }

    @Test
    void streakCountsConsecutiveDaysEndingToday() {
        when(userRepository.findByUid("u1")).thenReturn(Optional.of(user()));
        when(caseCompletionRepository.findByUserIdOrderByCompletedAtAsc(7L)).thenReturn(List.of(
                completedOn(10), completedOn(1), completedOn(0)));

        StreakDto dto = progressService.streak("u1");

        assertThat(dto.getCurrentStreak()).isEqualTo(2);
        assertThat(dto.getBestStreak()).isEqualTo(2);
    }

    @Test
    void streakIsZeroWithoutCompletions() {
        when(userRepository.findByUid("u1")).thenReturn(Optional.of(user()));
        when(caseCompletionRepository.findByUserIdOrderByCompletedAtAsc(7L)).thenReturn(List.of());

        StreakDto dto = progressService.streak("u1");

        assertThat(dto.getCurrentStreak()).isZero();
        assertThat(dto.getBestStreak()).isZero();
    }

    @Test
    void streakCountsWhenLastCompletionWasYesterday() {
        when(userRepository.findByUid("u1")).thenReturn(Optional.of(user()));
        when(caseCompletionRepository.findByUserIdOrderByCompletedAtAsc(7L))
                .thenReturn(List.of(completedOn(2), completedOn(1)));

        StreakDto dto = progressService.streak("u1");

        assertThat(dto.getCurrentStreak()).isEqualTo(2);
        assertThat(dto.getBestStreak()).isEqualTo(2);
    }

    @Test
    void streakCurrentDropsWhenTheLastDayIsOlderThanYesterday() {
        when(userRepository.findByUid("u1")).thenReturn(Optional.of(user()));
        when(caseCompletionRepository.findByUserIdOrderByCompletedAtAsc(7L))
                .thenReturn(List.of(completedOn(5), completedOn(4)));

        StreakDto dto = progressService.streak("u1");

        assertThat(dto.getCurrentStreak()).isZero();
        assertThat(dto.getBestStreak()).isEqualTo(2);
    }

    @Test
    void streakFailsWhenUserMissing() {
        when(userRepository.findByUid("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> progressService.streak("ghost"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void weeklyLeaderboardMapsAggregatedRowsInOrder() {
        when(caseCompletionRepository.sumXpByUserSince(any(OffsetDateTime.class)))
                .thenReturn(List.of(new Row(2L, 75L), new Row(1L, 30L)));
        when(userRepository.findAllById(anyList())).thenReturn(List.of(
                User.builder().id(1L).firstName("Ada").lastName("L").photo("a").build(),
                User.builder().id(2L).firstName("Bob").lastName("M").photo("b").build()));

        List<LeaderboardEntry> entries = progressService.weeklyLeaderboard();

        assertThat(entries).extracting(LeaderboardEntry::getUserId).containsExactly(2L, 1L);
        assertThat(entries.get(0).getXp()).isEqualTo(75);
        assertThat(entries.get(1).getFirstName()).isEqualTo("Ada");
    }

    @Test
    void weeklyLeaderboardIsEmptyWithoutCompletions() {
        when(caseCompletionRepository.sumXpByUserSince(any(OffsetDateTime.class)))
                .thenReturn(List.of());

        assertThat(progressService.weeklyLeaderboard()).isEmpty();
        verify(userRepository, never()).findAllById(anyList());
    }

    @Test
    void weekStartsOnMondayMidnightUtc() {
        OffsetDateTime start = ProgressService.startOfWeekUtc();

        assertThat(start.toLocalDate().getDayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
        assertThat(start.toLocalTime().getHour()).isZero();
        assertThat(start.getOffset()).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    void xpFormulaRewardsPerfectScores() {
        assertThat(ProgressService.xpForScore(4)).isEqualTo(125);
        assertThat(ProgressService.xpForScore(3)).isEqualTo(75);
        assertThat(ProgressService.xpForScore(1)).isEqualTo(25);
        assertThat(ProgressService.xpForScore(0)).isZero();
    }

    private static final class Row implements WeeklyXpRow {

        private final Long userId;
        private final Long xp;

        private Row(Long userId, Long xp) {
            this.userId = userId;
            this.xp = xp;
        }

        @Override
        public Long getUserId() {
            return userId;
        }

        @Override
        public Long getXp() {
            return xp;
        }
    }
}