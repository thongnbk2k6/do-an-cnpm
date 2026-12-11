package com.example.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.backend.entity.*;
import com.example.backend.security.JwtService;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** FR-01, FR-02: hồ sơ, đổi mật khẩu và sổ địa chỉ (/me). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MeIntegrationTest {
    private static final String ADDRESS = """
            {"label":"%s","recipientName":"An","phone":"0901234567","street":"1 Lý Thường Kiệt","ward":"P.14","province":"HCM"%s}
            """;
    @Autowired MockMvc mvc;
    @Autowired EntityManager em;
    @Autowired JwtService jwt;
    @Autowired PasswordEncoder passwords;

    private User customer() {
        var user = new User(UUID.randomUUID(), UUID.randomUUID() + "@example.test", "Khách", passwords.encode("OldPass123"), Role.CUSTOMER);
        em.persist(user);
        em.persist(new Customer(user, null));
        em.flush();
        return user;
    }
    private String bearer(User u) { return "Bearer " + jwt.generateAccessToken(u); }

    @Test
    void profileCanBeReadAndUpdated() throws Exception {
        String token = bearer(customer());
        mvc.perform(patch("/api/v1/me").header("Authorization", token).contentType("application/json")
                        .content("{\"fullName\":\"  Nguyễn An \",\"phone\":\"0909 123 456\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Nguyễn An"));
        mvc.perform(get("/api/v1/me").header("Authorization", token))
                .andExpect(jsonPath("$.phone").value("0909 123 456")).andExpect(jsonPath("$.role").value("CUSTOMER"));
        mvc.perform(patch("/api/v1/me").header("Authorization", token).contentType("application/json").content("{\"phone\":\"abc\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void passwordChangeChecksCurrentPasswordAndAllowsNewLogin() throws Exception {
        User user = customer();
        String token = bearer(user);
        mvc.perform(post("/api/v1/me/password").header("Authorization", token).contentType("application/json")
                .content("{\"currentPassword\":\"wrong\",\"newPassword\":\"NewPass123\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/me/password").header("Authorization", token).contentType("application/json")
                .content("{\"currentPassword\":\"OldPass123\",\"newPassword\":\"NewPass123\"}")).andExpect(status().isNoContent());
        em.flush();
        mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                .content("{\"email\":\"" + user.getEmail() + "\",\"password\":\"NewPass123\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                .content("{\"email\":\"" + user.getEmail() + "\",\"password\":\"OldPass123\"}")).andExpect(status().isUnauthorized());
    }

    @Test
    void addressBookKeepsExactlyOneDefault() throws Exception {
        String token = bearer(customer());
        String first = mvc.perform(post("/api/v1/me/addresses").header("Authorization", token).contentType("application/json")
                        .content(ADDRESS.formatted("Nhà", "")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.isDefault").value(true))
                .andReturn().getResponse().getContentAsString();
        String second = mvc.perform(post("/api/v1/me/addresses").header("Authorization", token).contentType("application/json")
                        .content(ADDRESS.formatted("Công ty", ",\"isDefault\":true")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.isDefault").value(true))
                .andReturn().getResponse().getContentAsString();
        String firstId = JsonPath.read(first, "$.id"), secondId = JsonPath.read(second, "$.id");
        mvc.perform(get("/api/v1/me/addresses").header("Authorization", token))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(secondId))
                .andExpect(jsonPath("$[0].isDefault").value(true))
                .andExpect(jsonPath("$[1].isDefault").value(false));
        mvc.perform(put("/api/v1/me/addresses/" + firstId).header("Authorization", token).contentType("application/json")
                .content("{\"isDefault\":true}")).andExpect(status().isOk()).andExpect(jsonPath("$.label").value("Nhà"));
        mvc.perform(delete("/api/v1/me/addresses/" + firstId).header("Authorization", token)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/me/addresses").header("Authorization", token))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].isDefault").value(true));
        mvc.perform(post("/api/v1/me/addresses").header("Authorization", token).contentType("application/json")
                .content("{\"street\":\"x\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void addressesAreOwnedAndCustomerOnly() throws Exception {
        String mine = bearer(customer());
        String json = mvc.perform(post("/api/v1/me/addresses").header("Authorization", mine).contentType("application/json")
                .content(ADDRESS.formatted("Nhà", ""))).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(json, "$.id");
        mvc.perform(delete("/api/v1/me/addresses/" + id).header("Authorization", bearer(customer()))).andExpect(status().isNotFound());

        var staffUser = new User(UUID.randomUUID(), UUID.randomUUID() + "@example.test", "NV", "x", Role.STAFF);
        em.persist(staffUser);
        em.persist(new Staff(staffUser, Set.of()));
        em.flush();
        mvc.perform(get("/api/v1/me/addresses").header("Authorization", bearer(staffUser))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/me").header("Authorization", bearer(staffUser))).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STAFF"));
    }
}
