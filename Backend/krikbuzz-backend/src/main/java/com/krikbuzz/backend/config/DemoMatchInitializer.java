package com.krikbuzz.backend.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.krikbuzz.backend.service.interfaces.MatchService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DemoMatchInitializer implements CommandLineRunner {

    private final MatchService matchService;

    @Override
    public void run(String... args) {
        matchService.createDemoMatchIfNotExists();
        System.out.println("Demo match initialized successfully!");
    }
}
