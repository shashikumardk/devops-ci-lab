package com.devopslab.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.regex.Pattern;

/** Pure Java arithmetic; no HTTP or framework dependencies. */
public final class CalculatorEngine {
    private static final int MAX_LENGTH = 100;
    private static final Pattern DECIMAL = Pattern.compile("-?[0-9]+(?:\\.[0-9]+)?");

    public String calculate(String left, String right, String operation) {
        BigDecimal a = parse(left);
        BigDecimal b = parse(right);
        if (operation == null) {
            throw new IllegalArgumentException("Choose an operation.");
        }
        BigDecimal result = switch (operation) {
            case "add" -> a.add(b);
            case "subtract" -> a.subtract(b);
            case "multiply" -> a.multiply(b);
            case "divide" -> {
                if (b.signum() == 0) {
                    throw new IllegalArgumentException("Cannot divide by zero.");
                }
                yield a.divide(b, MathContext.DECIMAL128);
            }
            default -> throw new IllegalArgumentException("Unknown operation.");
        };
        String output = result.stripTrailingZeros().toPlainString();
        if (output.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Result exceeds the supported length.");
        }
        return output;
    }

    private BigDecimal parse(String value) {
        if (value == null || value.length() > MAX_LENGTH || !DECIMAL.matcher(value).matches()) {
            throw new IllegalArgumentException("Enter a valid decimal number (up to 100 characters).");
        }
        return new BigDecimal(value);
    }
}
