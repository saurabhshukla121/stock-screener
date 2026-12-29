package com.stockscreener.api.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticationFlowIntegrationTest.FakeIdentityConfiguration.class)
class InstrumentSearchIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void protectsSearchAndFindsHistoricalSymbolsWithoutDuplicateNameResults() throws Exception {
        mvc.perform(get("/api/instruments").param("q", "ZDEM"))
                .andExpect(status().isUnauthorized());

        Cookie session = mvc.perform(post("/api/auth/sign-in")
                        .header("Origin", "http://localhost:3000")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"researcher@example.com","password":"correct-horse-battery-staple"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("northstar_session");

        mvc.perform(get("/api/instruments").cookie(session).param("q", "ZDEM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].symbol").value("ZNST"))
                .andExpect(jsonPath("$.items[0].matchedSymbol").value("ZDEM"))
                .andExpect(jsonPath("$.items[0].synthetic").value(true));

        mvc.perform(get("/api/instruments").cookie(session).param("q", "Northstar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1));

        mvc.perform(get("/api/instruments").cookie(session).param("q", "%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));

        mvc.perform(get("/api/instruments/11111111-1111-4111-8111-111111111111").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instrument.symbol").value("ZNST"))
                .andExpect(jsonPath("$.symbols.length()").value(2));
    }
}
