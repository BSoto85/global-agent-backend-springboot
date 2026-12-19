package com.globalagent.repository;

import com.globalagent.model.entity.QuestionYounger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface QuestionYoungerRepository extends JpaRepository<QuestionYounger, Long> {

    List<QuestionYounger> findByCaseFileArticleId(Integer articleId);

    List<QuestionYounger> findByCaseFileId(Long caseFileId);

    @Modifying
    @Transactional
    void deleteByCaseFileId(Long caseFileId);
}
