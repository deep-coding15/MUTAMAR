package com.mutamar.submission.dto;

import com.mutamar.submission.PaperStatus;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DecidePaperRequest {
    private PaperStatus decision;
    private String message;
}
