package com.devops.books.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CoverControllerTest {


    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CoverController()).build();
    }

    @Test
    void coverReturnsFile() throws Exception {
        mockMvc.perform(get("/api/covers").param("name", "book1.txt"))
                .andExpect(status().isOk());
    }

    @Test
    void coverRejectsPathTraversal() throws Exception {
        mockMvc.perform(get("/api/covers").param("name", "../pom.xml"))
                .andExpect(status().isNotFound());
    }
}