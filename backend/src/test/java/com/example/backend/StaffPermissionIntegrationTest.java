package com.example.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.backend.entity.*;
import com.example.backend.security.JwtService;
import jakarta.persistence.EntityManager;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Owner cấp / thu quyền flash sale và CRM cho nhân viên (FR-FS-10, FR-CRM-09). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StaffPermissionIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired EntityManager em;
    @Autowired JwtService jwt;
    @Autowired JdbcTemplate jdbc;

    private User account(Role role, Set<String> permissions) {
        var user = new User(UUID.randomUUID(), UUID.randomUUID() + "@example.test", "Nhân viên", "x", role);
        em.persist(user);
        em.persist(new Staff(user, permissions));
        em.flush();
        return user;
    }

    private String bearer(User user) { return "Bearer " + jwt.generateAccessToken(user); }

    private String permissions(String path, String token, String json) throws Exception {
        return mvc.perform(patch(path).header("Authorization", token).contentType("application/json").content(json))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void ownerGrantsAndRevokesFlashSaleAccess() throws Exception {
        String owner = bearer(account(Role.OWNER, Set.of()));
        User staff = account(Role.STAFF, StaffPermission.DEFAULT_STAFF);
        String staffToken = bearer(staff);
        String path = "/api/v1/admin/staff/" + staff.getId() + "/permissions";

        mvc.perform(get("/api/v1/admin/flash-sales").header("Authorization", staffToken)).andExpect(status().isForbidden());

        mvc.perform(patch(path).header("Authorization", owner).contentType("application/json")
                        .content("{\"permissions\":[\"FLASH_SALE_MANAGE\",\"CRM_MARKETING\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions.length()").value(5));
        mvc.perform(get("/api/v1/admin/flash-sales").header("Authorization", staffToken)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/admin/crm/access").header("Authorization", staffToken)).andExpect(status().isOk());
        em.flush();
        Integer audits = jdbc.queryForObject("select count(*) from audit_logs where action = 'STAFF_PERMISSIONS_CHANGED' and resource_id = ?",
                Integer.class, staff.getId().toString());
        org.junit.jupiter.api.Assertions.assertEquals(1, audits);

        mvc.perform(patch(path).header("Authorization", owner).contentType("application/json")
                        .content("{\"permissions\":[\"CRM_MARKETING\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions[?(@ == 'FLASH_SALE_MANAGE')]").isEmpty())
                .andExpect(jsonPath("$.permissions[?(@ == 'ORDER_MANAGE')]").isNotEmpty());
        em.clear();
        mvc.perform(get("/api/v1/admin/flash-sales").header("Authorization", staffToken)).andExpect(status().isForbidden());
    }

    @Test
    void rejectsUnknownPermissionsOwnersAndNonOwners() throws Exception {
        User ownerUser = account(Role.OWNER, Set.of());
        String owner = bearer(ownerUser);
        User staff = account(Role.STAFF, StaffPermission.DEFAULT_STAFF);
        String path = "/api/v1/admin/staff/" + staff.getId() + "/permissions";

        mvc.perform(patch(path).header("Authorization", owner).contentType("application/json")
                .content("{\"permissions\":[\"STAFF_MANAGE\"]}")).andExpect(status().isBadRequest());
        mvc.perform(patch("/api/v1/admin/staff/" + ownerUser.getId() + "/permissions").header("Authorization", owner)
                .contentType("application/json").content("{\"permissions\":[]}")).andExpect(status().isNotFound());
        mvc.perform(patch(path).header("Authorization", bearer(staff)).contentType("application/json")
                .content("{\"permissions\":[\"FLASH_SALE_MANAGE\"]}")).andExpect(status().isForbidden());
    }

    @Test
    void staffListShowsPermissions() throws Exception {
        String owner = bearer(account(Role.OWNER, Set.of()));
        User staff = account(Role.STAFF, Set.of(StaffPermission.ORDER_MANAGE, StaffPermission.CRM_MARKETING));
        mvc.perform(get("/api/v1/admin/staff").param("size", "100").header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == '" + staff.getId() + "')].permissions[0]").value("CRM_MARKETING"));
    }
}
