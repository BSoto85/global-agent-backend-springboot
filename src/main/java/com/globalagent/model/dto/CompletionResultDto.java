package com.globalagent.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompletionResultDto {

    private int xpAwarded;

    /** True when the case was already completed before: a practice replay awards nothing. */
    private boolean practice;

    private int currentStreak;

    private int bestStreak;

    /** Updated stats snapshot so the client can render without a second fetch. */
    private StatsDto stats;
}