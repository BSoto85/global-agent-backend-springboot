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
import com.globalagent.util.DtoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Tracks first-time case completions: the XP economy (first solve pays, replays
 * are practice), streaks, and the weekly leaderboard.
 */
@Service
@RequiredArgsConstructor
public class ProgressService {

    private final CaseCompletionRepository caseCompletionRepository;
    private final UserRepository userRepository;
    private final StatsRepository statsRepository;

    @Transactional
    public CompletionResultDto recordCompletion(String uid, CompleteRequest request) {
        User user = userRepository.findByUid(uid)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with uid: " + uid));

        Stats stats = statsRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Stats not found for user: " + user.getId()));

        boolean practice = caseCompletionRepository
                .findByUserIdAndArticleId(user.getId(), request.getArticleId())
                .isPresent();

        int xpAwarded = 0;
        if (!practice) {
            xpAwarded = xpForScore(request.getScore());
            caseCompletionRepository.save(CaseCompletion.builder()
                    .user(user)
                    .articleId(request.getArticleId())
                    .xpAwarded(xpAwarded)
                    .build());

            stats.setXp(stats.getXp() + xpAwarded);
            stats.setGamesPlayed(stats.getGamesPlayed() + 1);
            stats.setQuestionsCorrect(stats.getQuestionsCorrect() + request.getScore());
            stats.setQuestionsWrong(stats.getQuestionsWrong() + (request.getTotalQuestions() - request.getScore()));
            statsRepository.save(stats);
        }

        Streaks streaks = computeStreaks(
                caseCompletionRepository.findByUserIdOrderByCompletedAtAsc(user.getId()));

        return CompletionResultDto.builder()
                .xpAwarded(xpAwarded)
                .practice(practice)
                .currentStreak(streaks.current())
                .bestStreak(streaks.best())
                .stats(DtoMapper.toStatsDto(stats))
                .build();
    }

    @Transactional(readOnly = true)
    public StreakDto streak(String uid) {
        User user = userRepository.findByUid(uid)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with uid: " + uid));
        Streaks streaks = computeStreaks(
                caseCompletionRepository.findByUserIdOrderByCompletedAtAsc(user.getId()));
        return StreakDto.builder()
                .currentStreak(streaks.current())
                .bestStreak(streaks.best())
                .build();
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntry> weeklyLeaderboard() {
        return weeklyLeaderboardSince(startOfWeekUtc());
    }

    List<LeaderboardEntry> weeklyLeaderboardSince(OffsetDateTime since) {
        List<WeeklyXpRowHolder> rows = caseCompletionRepository.sumXpByUserSince(since)
                .stream()
                .map(row -> new WeeklyXpRowHolder(row.getUserId(), row.getXp()))
                .toList();
        if (rows.isEmpty()) {
            return List.of();
        }

        Map<Long, User> usersById = userRepository.findAllById(
                        rows.stream().map(WeeklyXpRowHolder::userId).toList())
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return rows.stream()
                .map(row -> {
                    User user = usersById.get(row.userId());
                    return LeaderboardEntry.builder()
                            .userId(user.getId())
                            .firstName(user.getFirstName())
                            .lastName(user.getLastName())
                            .photo(user.getPhoto())
                            .xp(row.xp().intValue())
                            .build();
                })
                .toList();
    }

    static OffsetDateTime startOfWeekUtc() {
        return LocalDate.now(ZoneOffset.UTC)
                .with(DayOfWeek.MONDAY)
                .atStartOfDay(ZoneOffset.UTC)
                .toOffsetDateTime();
    }

    static int xpForScore(int score) {
        return score == 4 ? 125 : score * 25;
    }

    private Streaks computeStreaks(List<CaseCompletion> completions) {
        List<LocalDate> days = completions.stream()
                .map(c -> c.getCompletedAt().toInstant().atZone(ZoneOffset.UTC).toLocalDate())
                .distinct()
                .sorted()
                .toList();

        int best = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate day : days) {
            run = previous != null && day.equals(previous.plusDays(1)) ? run + 1 : 1;
            best = Math.max(best, run);
            previous = day;
        }

        int current = 0;
        if (!days.isEmpty()) {
            LocalDate cursor = days.get(days.size() - 1);
            LocalDate today = LocalDate.now(ZoneOffset.UTC);
            if (cursor.equals(today) || cursor.equals(today.minusDays(1))) {
                current = 1;
                for (int i = days.size() - 2; i >= 0; i--) {
                    if (!days.get(i).equals(cursor.minusDays(1))) {
                        break;
                    }
                    current++;
                    cursor = cursor.minusDays(1);
                }
            }
        }

        return new Streaks(current, best);
    }

    private record Streaks(int current, int best) {
    }

    private record WeeklyXpRowHolder(Long userId, Long xp) {
    }
}