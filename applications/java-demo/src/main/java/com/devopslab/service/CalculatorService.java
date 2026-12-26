package com.devopslab.service;

import org.springframework.stereotype.Service;

@Service
public class CalculatorService {
    private final CalculatorEngine engine = new CalculatorEngine();

    public String calculate(String left, String right, String operation) {
        return engine.calculate(left, right, operation);
    }
}
