package com.krikbuzz.backend.event;

import com.krikbuzz.backend.dto.response.BallResponse;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BallCreatedEvent {

    private final String matchKey;
    private final BallResponse ballResponse;
}
