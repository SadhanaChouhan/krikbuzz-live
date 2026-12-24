
package com.krikbuzz.backend.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PredictionRequest {

    @NotNull
    @Min(1)
    private Integer innings;

    @NotNull
    @Min(1)
    private Integer over;

    @NotBlank
    private String bucket;
}

