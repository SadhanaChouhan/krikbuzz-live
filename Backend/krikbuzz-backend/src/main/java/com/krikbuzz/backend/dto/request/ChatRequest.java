package com.krikbuzz.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChatRequest {

    @NotBlank(message = "Message cannot be empty")
    @Size(
        max = 500,
        message = "Message cannot exceed 500 characters"
    )
    private String text;
}
