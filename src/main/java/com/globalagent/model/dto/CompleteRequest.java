package com.globalagent.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompleteRequest {

    @NotNull
    private Integer articleId;

    @Min(0)
    private int score;

    @Min(0)
    private int totalQuestions;
}