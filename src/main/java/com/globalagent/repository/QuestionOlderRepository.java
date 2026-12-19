package com.globalagent.repository;

import com.globalagent.model.entity.QuestionOlder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface QuestionOlderRepository extends JpaRepository<QuestionOlder, Long> {

    List<QuestionOlder> findByCaseFileArticleId(Integer articleId);

    List<QuestionOlder> findByCaseFileId(Long caseFileId);

    @Modifying
    @Transactional
    void deleteByCaseFileId(Long caseFileId);
}
