package com.devopslab.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class CalculatorServiceTest {
    private final CalculatorService service = new CalculatorService();

    @ParameterizedTest
    @CsvSource({
        "2,3,add,5",
        "0.1,0.2,add,0.3",
        "5,8,subtract,-3",
        "-4,2,multiply,-8",
        "7,2,divide,3.5",
        "0,5,divide,0",
        "1,3,divide,0.3333333333333333333333333333333333"
    })
    void calculates(String left, String right, String operation, String expected) {
        assertEquals(expected, service.calculate(left, right, operation));
    }

    @Test void rejectsDivisionByZero() {
        assertEquals("Cannot divide by zero.",
            assertThrows(IllegalArgumentException.class,
                () -> service.calculate("1", "0.00", "divide")).getMessage());
    }

    @Test void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> service.calculate("NaN", "2", "add"));
        assertThrows(IllegalArgumentException.class, () -> service.calculate(null, "2", "add"));
        assertThrows(IllegalArgumentException.class, () -> service.calculate("9".repeat(101), "2", "add"));
        assertThrows(IllegalArgumentException.class, () -> service.calculate("1", "2", "power"));
        assertThrows(IllegalArgumentException.class, () -> service.calculate("1", "2", null));
    }

    @Test void rejectsOversizedResult() {
        assertThrows(IllegalArgumentException.class,
            () -> service.calculate("9".repeat(70), "9".repeat(70), "multiply"));
    }
}
