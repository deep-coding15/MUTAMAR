package com.mutamar.submission;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

public interface PaperAuthorRepository extends JpaRepository<PaperAuthor, Long> {

    List<PaperAuthor> findByUserIdOrderByPaperSubmittedAtDesc(Long userId);

    @Query("""
        SELECT CASE WHEN COUNT(pa) > 0 THEN true ELSE false END
        FROM PaperAuthor pa
        WHERE pa.user.id = :reviewerId
          AND pa.paper.id <> :paperId
          AND EXISTS (
              SELECT pa2 FROM PaperAuthor pa2
              WHERE pa2.paper = pa.paper
                AND pa2.user.id IN :coAuthorIds
          )
        """)
    boolean existsPriorCoAuthorshipWith(
            @Param("reviewerId") Long reviewerId,
            @Param("paperId") Long paperId,
            @Param("coAuthorIds") Set<Long> coAuthorIds);
}
