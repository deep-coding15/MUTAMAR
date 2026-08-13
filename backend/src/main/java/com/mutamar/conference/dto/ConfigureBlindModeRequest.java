package com.mutamar.conference.dto;

import com.mutamar.conference.BlindMode;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConfigureBlindModeRequest {

    @NotNull(message = "blindMode is required")
    private BlindMode mode;
}
