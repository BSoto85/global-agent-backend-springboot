package com.globalagent.controller;

import com.google.firebase.auth.FirebaseToken;
import com.globalagent.exception.UnauthorizedException;
import com.globalagent.model.dto.CompleteRequest;
import com.globalagent.model.dto.CompletionResultDto;
import com.globalagent.model.dto.LeaderboardEntry;
import com.globalagent.model.dto.StatsDto;
import com.globalagent.model.dto.StreakDto;
import com.globalagent.model.dto.UpdateStatsRequest;
import com.globalagent.service.ProgressService;
import com.globalagent.service.StatsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;
    private final ProgressService progressService;

    @GetMapping("/leaderboard")
    public ResponseEntity<List<LeaderboardEntry>> getLeaderboard() {
        return ResponseEntity.ok(statsService.getLeaderboard());
    }

    @GetMapping("/leaderboard/weekly")
    public ResponseEntity<List<LeaderboardEntry>> getWeeklyLeaderboard() {
        return ResponseEntity.ok(progressService.weeklyLeaderboard());
    }

    @PostMapping("/complete")
    public ResponseEntity<CompletionResultDto> completeCase(
            @Valid @RequestBody CompleteRequest request,
            HttpServletRequest httpRequest) {
        FirebaseToken token = (FirebaseToken) httpRequest.getAttribute("firebaseUser");
        if (token == null) {
            throw new UnauthorizedException("No token provided");
        }
        return ResponseEntity.ok(progressService.recordCompletion(token.getUid(), request));
    }

    @GetMapping("/streak")
    public ResponseEntity<StreakDto> getStreak(HttpServletRequest httpRequest) {
        FirebaseToken token = (FirebaseToken) httpRequest.getAttribute("firebaseUser");
        if (token == null) {
            throw new UnauthorizedException("No token provided");
        }
        return ResponseEntity.ok(progressService.streak(token.getUid()));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<StatsDto> getStatsByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(statsService.getStatsByUserId(userId));
    }

    @PutMapping("/{userId}")
    public ResponseEntity<StatsDto> updateStats(@PathVariable Long userId,
                                                @RequestBody UpdateStatsRequest request) {
        return ResponseEntity.ok(statsService.updateStats(userId, request));
    }
}
