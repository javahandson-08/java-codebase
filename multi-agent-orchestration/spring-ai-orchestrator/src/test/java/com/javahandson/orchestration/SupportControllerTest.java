package com.javahandson.orchestration;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Starts the whole Spring Boot app with the fake model and calls the endpoint. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("fake")
class SupportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void askEndpointRunsTheWholeOrchestration() throws Exception {
        mockMvc.perform(post("/api/hr/ask")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("Why is leave request L-1042 still pending?"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("PENDING_APPROVAL")))
                .andExpect(content().string(containsString("Ravi Kumar")));
    }
}
