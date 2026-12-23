package com.globalagent.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "case_completions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "article_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CaseCompletion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "article_id", nullable = false)
    private Integer articleId;

    @Column(name = "xp_awarded", nullable = false)
    private Integer xpAwarded;

    @CreationTimestamp
    @Column(name = "completed_at", updatable = false)
    private OffsetDateTime completedAt;
}