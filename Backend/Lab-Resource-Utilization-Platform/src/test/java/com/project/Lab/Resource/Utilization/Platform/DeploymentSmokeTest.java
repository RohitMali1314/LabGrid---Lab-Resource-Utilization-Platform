package com.project.Lab.Resource.Utilization.Platform;

import com.project.Lab.Resource.Utilization.Platform.repository.RoleRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import java.util.Map;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DeploymentSmokeTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired RoleRepository roles;
    @Test void healthAndDatabaseReady() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/api/ready")).andExpect(status().isOk()).andExpect(jsonPath("$.database").value("UP"));
    }
    @Test void adminRegistrationForbidden() throws Exception {
        int admin = roles.findByRoleName("SYSTEM_ADMIN").orElseThrow().getRoleId();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("firstName","Test","lastName","Account","email","blocked@example.test","password","test-only-pass-123","roleId",admin))))
            .andExpect(status().isForbidden());
    }
    @Test void studentCanRegisterAndLoginButCannotApprove() throws Exception {
        String email = "student-"+UUID.randomUUID()+"@example.test";
        String password = "test-only-pass-123";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("firstName","Test","lastName","Student","email",email,"password",password))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("STUDENT"));
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("email",email,"password",password))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = json.readTree(response).get("token").asText();
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("STUDENT"));
        mvc.perform(get("/api/bookings/my-bookings").header("Authorization","Bearer "+token)).andExpect(status().isOk());
        mvc.perform(put("/api/bookings/1/approve").header("Authorization","Bearer "+token)).andExpect(status().isForbidden());
        mvc.perform(get("/api/bookings")).andExpect(status().isUnauthorized());
    }
}
