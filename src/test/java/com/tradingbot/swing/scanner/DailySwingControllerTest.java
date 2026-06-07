package com.tradingbot.swing.scanner;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DailySwingControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void intelligenceNvdaDoesNot500() throws Exception {
        mockMvc.perform(get("/api/swing/intelligence/NVDA"))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    if (code >= 500) {
                        throw new AssertionError(
                                "HTTP " + code + ": " + result.getResponse().getContentAsString()
                        );
                    }
                });
    }
}
