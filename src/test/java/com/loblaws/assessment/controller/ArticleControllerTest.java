package com.loblaws.assessment.controller;

import com.loblaws.assessment.exception.BackendApiException;
import com.loblaws.assessment.exception.InvalidRequestException;
import com.loblaws.assessment.service.ArticleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ArticleController.class)
class ArticleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ArticleService articleService;

    @Test
    void returnsHistory() throws Exception {
        when(articleService.getArticles("epaga", 1)).thenReturn(new String[]{"Title A", "Title B"});

        mockMvc.perform(get("/api/authorHistory").param("author", "epaga"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("Title A"))
                .andExpect(jsonPath("$[1]").value("Title B"));
    }

    @Test
    void backendFailureReturns502ProblemDetail() throws Exception {
        when(articleService.getArticles("epaga", 1))
                .thenThrow(new BackendApiException("articles returned HTTP 500", null, false));

        mockMvc.perform(get("/api/authorHistory").param("author", "epaga"))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.detail").value("The article backend is unavailable or returned an invalid response."));
    }

    @Test
    void backendTimeoutReturns504ProblemDetail() throws Exception {
        when(articleService.getArticles("epaga", 1))
                .thenThrow(new BackendApiException("articles call failed", null, true));

        mockMvc.perform(get("/api/authorHistory").param("author", "epaga"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.status").value(504));
    }

    @Test
    void missingAuthorReturns400ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/authorHistory"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void invalidRequestReturns400ProblemDetail() throws Exception {
        when(articleService.getArticles("epaga", 0))
                .thenThrow(new InvalidRequestException("page must be 1 or greater"));

        mockMvc.perform(get("/api/authorHistory").param("author", "epaga").param("page", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.detail").value("page must be 1 or greater"));
    }
}
