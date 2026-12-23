package com.krikbuzz.backend.dto.response;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BallsResponse {

    private List<BallResponse> balls;
}
