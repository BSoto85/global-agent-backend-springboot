package com.globalagent.repository;

import com.globalagent.model.entity.CaseCompletion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface CaseCompletionRepository extends JpaRepository<CaseCompletion, Long> {

    Optional<CaseCompletion> findByUserIdAndArticleId(Long userId, Integer articleId);

    List<CaseCompletion> findByUserIdOrderByCompletedAtAsc(Long userId);

    @Query("""
            SELECT c.user.id AS userId, SUM(c.xpAwarded) AS xp
            FROM CaseCompletion c
            WHERE c.completedAt >= :since
            GROUP BY c.user.id
            ORDER BY SUM(c.xpAwarded) DESC
            """)
    List<WeeklyXpRow> sumXpByUserSince(OffsetDateTime since);
}