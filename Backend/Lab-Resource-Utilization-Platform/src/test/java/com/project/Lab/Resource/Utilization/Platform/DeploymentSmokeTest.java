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
    @Autowired com.project.Lab.Resource.Utilization.Platform.repository.UserRepository users;
    @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;
    private static final String PASSWORD = "test-only-pass-123";

    private String registerAs(String email, String role, String expected) throws Exception {
        String response = mvc.perform(post("/api/auth/register-role").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("firstName","Test","lastName","Applicant","email",email,"password",PASSWORD,"requestedRole",role))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value(expected))
            .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asText();
    }

    private String loginToken(String email) throws Exception {
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("email",email,"password",PASSWORD))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asText();
    }

    @Test void researcherCanRegisterDirectly() throws Exception {
        String email = "researcher-"+UUID.randomUUID()+"@example.test";
        registerAs(email, "RESEARCHER", "RESEARCHER");
        String token = loginToken(email);
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("RESEARCHER"));
        mvc.perform(get("/api/users").header("Authorization","Bearer "+token)).andExpect(status().isForbidden());
    }

    @Test void requestedStaffRolesNeverGiveImmediatePrivileges() throws Exception {
        for (String role : java.util.List.of("LAB_TECHNICIAN","LAB_MANAGER","DEPARTMENT_HEAD","INSTITUTION_ADMIN","SYSTEM_ADMIN")) {
            String email = "request-"+UUID.randomUUID()+"@example.test";
            String token = registerAs(email, role, "STUDENT");
            mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.requestedRole").value(role));
            mvc.perform(get("/api/users").header("Authorization","Bearer "+token)).andExpect(status().isForbidden());
            int id = users.findByEmail(email).orElseThrow().getUserId();
            mvc.perform(put("/api/users/{id}/role-request", id).param("expectedRole",role).param("approve","true")
                .header("Authorization","Bearer "+token)).andExpect(status().isForbidden());
        }
    }

    @Test void systemAdminCanApproveRequestAndOldTokenCannotEscalate() throws Exception {
        String email = "manager-"+UUID.randomUUID()+"@example.test";
        String token = registerAs(email, "LAB_MANAGER", "STUDENT");
        var target = users.findByEmail(email).orElseThrow();
        var admin = new com.project.Lab.Resource.Utilization.Platform.entity.User();
        admin.setFirstName("Test"); admin.setLastName("Admin"); admin.setName("Test Admin");
        admin.setEmail("test-admin-"+UUID.randomUUID()+"@example.test");
        admin.setPassword(encoder.encode(PASSWORD)); admin.setRole(roles.findByRoleName("SYSTEM_ADMIN").orElseThrow());
        admin.setInstitutionId(target.getInstitutionId()); admin.setIsActive(true); admin.setCreatedAt(java.time.LocalDateTime.now());
        users.save(admin);
        String auth = "Bearer "+loginToken(admin.getEmail());
        mvc.perform(put("/api/users/{id}/role-request", target.getUserId()).param("expectedRole","SYSTEM_ADMIN")
            .param("approve","true").header("Authorization",auth)).andExpect(status().isConflict());
        mvc.perform(put("/api/users/{id}/role-request", target.getUserId()).param("expectedRole","LAB_MANAGER")
            .param("approve","true").header("Authorization",auth)).andExpect(status().isOk())
            .andExpect(jsonPath("$.role.roleName").value("LAB_MANAGER"));
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+token)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+loginToken(email))).andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("LAB_MANAGER"));
        String other = "reject-"+UUID.randomUUID()+"@example.test";
        String otherToken = registerAs(other, "SYSTEM_ADMIN", "STUDENT");
        int otherId = users.findByEmail(other).orElseThrow().getUserId();
        mvc.perform(put("/api/users/{id}/role-request", otherId).param("expectedRole","SYSTEM_ADMIN")
            .param("approve","false").header("Authorization",auth)).andExpect(status().isOk())
            .andExpect(jsonPath("$.role.roleName").value("STUDENT"));
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+otherToken)).andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("STUDENT")).andExpect(jsonPath("$.requestedRole").doesNotExist());
    }

    @Test void unknownRequestedRoleRejected() throws Exception {
        mvc.perform(post("/api/auth/register-role").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("firstName","Test","lastName","Applicant","email","bad-"+UUID.randomUUID()+"@example.test","password",PASSWORD,"requestedRole","SUPERUSER"))))
            .andExpect(status().isBadRequest());
    }
    @Test void healthAndDatabaseReady() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/api/ready")).andExpect(status().isOk()).andExpect(jsonPath("$.database").value("UP"));
    }
    @Test void clientCannotAssignPrivilegedRoleDuringRegistration() throws Exception {
        int admin = roles.findByRoleName("SYSTEM_ADMIN").orElseThrow().getRoleId();
        String email = "role-tamper-" + UUID.randomUUID() + "@example.test";
        String response = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("firstName","Test","lastName","Account","email",email,
                "password","test-only-pass-123","roleId",admin))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("STUDENT"))
            .andReturn().getResponse().getContentAsString();
        String token = json.readTree(response).get("token").asText();
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("STUDENT"));
        mvc.perform(get("/api/users").header("Authorization","Bearer " + token))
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
