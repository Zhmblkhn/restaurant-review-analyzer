package kz.reviewlens.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import kz.reviewlens.ApiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class AuthControllerTest extends ApiTest {

    @Test
    void tokenFromLoginOpensProfile() throws Exception {
        String body = login("Manager@Example.com", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andExpect(jsonPath("$.expires_in").value(28800))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.access_token");

        mockMvc.perform(get("/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("manager@example.com"))
                .andExpect(jsonPath("$.role").value("branch_manager"))
                .andExpect(jsonPath("$.organization.name").value("Dastarkhan"))
                .andExpect(jsonPath("$.branches[0].branch_id").value(firstBranch.getId()))
                .andExpect(jsonPath("$.password_hash").doesNotExist());
    }

    @ParameterizedTest
    @CsvSource({"owner@example.com, wrong-password", "nobody@example.com, correct-password"})
    void wrongCredentialsGiveTheSameError(String email, String password) throws Exception {
        login(email, password)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("unauthorized"))
                .andExpect(jsonPath("$.message").value("Wrong email or password"))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    void emptyPasswordIsRejected() throws Exception {
        login("owner@example.com", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("bad_request"))
                .andExpect(jsonPath("$.details[0].field").value("password"))
                .andExpect(jsonPath("$.details[0].message").value("must not be blank"));
    }

    @Test
    void disabledUserCannotLogInOrUseOldToken() throws Exception {
        String token = bearer(owner);
        owner.setEnabled(false);
        users.save(owner);

        login("owner@example.com", PASSWORD).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v1/auth/me").header("Authorization", token)).andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mockMvc.perform(get("/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.code").value("unauthorized"));
    }

    @Test
    void changedTokenIsRejected() throws Exception {
        String token = bearer(owner);
        String changed = token.substring(0, token.length() - 5) + "AAAAA";

        mockMvc.perform(get("/v1/auth/me").header("Authorization", changed)).andExpect(status().isUnauthorized());
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, password)));
    }
}
