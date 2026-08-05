package com.mutamar.conference.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class ConfigureCfpRequest {

    @NotNull
    private LocalDateTime openDate;

    @NotNull
    private LocalDateTime closeDate;
}
