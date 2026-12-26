package com.devopslab.controller;

import com.devopslab.service.CalculatorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CalculatorController.class)
@Import(CalculatorService.class)
class CalculatorControllerTest {
    @Autowired MockMvc mvc;

    @Test void returnsCalculation() throws Exception {
        mvc.perform(post("/api/calculate").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"left":"0.1","right":"0.2","operation":"add"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result").value("0.3"));
    }

    @Test void returnsBadRequestForDivisionByZero() throws Exception {
        mvc.perform(post("/api/calculate").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"left":"4","right":"0","operation":"divide"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Cannot divide by zero."));
    }

    @Test void rejectsUnknownOperation() throws Exception {
        mvc.perform(post("/api/calculate").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"left":"4","right":"2","operation":"power"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Unknown operation."));
    }

    @Test void rejectsMalformedJson() throws Exception {
        mvc.perform(post("/api/calculate").contentType(MediaType.APPLICATION_JSON).content("{"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Invalid calculation request."));
    }

    @Test void rejectsMissingOperand() throws Exception {
        mvc.perform(post("/api/calculate").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"left":"4","operation":"add"}
                    """))
            .andExpect(status().isBadRequest());
    }
}
