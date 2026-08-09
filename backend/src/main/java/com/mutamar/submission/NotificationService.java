package com.mutamar.submission;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public void notifyPaperDecision(Paper paper) {
        paper.getAuthors().stream()
                .filter(PaperAuthor::isCorrespondant)
                .findFirst()
                .ifPresent(correspondant -> {
                    log.info("DECISION NOTIFICATION — paper #{} '{}' → {} | to: {}",
                            paper.getId(), paper.getTitle(), paper.getStatus(),
                            correspondant.getEmail());
                    // TODO: send real email via mail provider
                });
    }
}
