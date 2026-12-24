package kz.reviewlens.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import kz.reviewlens.ApiTest;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class UserControllerTest extends ApiTest {

    private static final String NEW_USER = """
            {"email": "New@Example.com", "full_name": "New Manager", "password": "long-password",
             "role": "branch_manager"}
            """;

    @Test
    void listHasOnlyOwnOrganization() throws Exception {
        mockMvc.perform(get("/v1/users").header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].email").value("admin@example.com"));
    }

    @Test
    void createdUserCanLogIn() throws Exception {
        create(administrator, NEW_USER)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("new@example.com"))
                .andExpect(jsonPath("$.organization.name").value("Dastarkhan"));

        mockMvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"new@example.com\", \"password\": \"long-password\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void wrongUserIsRejected() throws Exception {
        create(owner, NEW_USER.replace("New@Example.com", "owner@example.com")).andExpect(status().isConflict());
        create(owner, NEW_USER.replace("long-password", "short")).andExpect(status().isBadRequest());
        create(owner, NEW_USER.replace("long-password", "п".repeat(40))).andExpect(status().isBadRequest());
        create(owner, NEW_USER.replace("branch_manager", "director")).andExpect(status().isBadRequest());
    }

    @Test
    void managerCannotManageUsers() throws Exception {
        create(manager, NEW_USER).andExpect(status().isForbidden());
        assignBranch(manager, manager, secondBranch, true).andExpect(status().isForbidden());
    }

    @Test
    void assignmentIsReplaced() throws Exception {
        assignBranch(owner, manager, secondBranch, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branches", hasSize(1)))
                .andExpect(jsonPath("$.branches[0].branch_id").value(secondBranch.getId()))
                .andExpect(jsonPath("$.branches[0].can_import").value(true));

        // the same branch again, only the permission changes
        assignBranch(owner, manager, secondBranch, false).andExpect(status().isOk());

        mockMvc.perform(get("/v1/branches").header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(secondBranch.getId()));
    }

    @Test
    void foreignBranchCannotBeAssigned() throws Exception {
        assignBranch(owner, manager, foreignBranch, false).andExpect(status().isForbidden());
        assignBranch(owner, administrator, firstBranch, false).andExpect(status().isBadRequest());
    }

    private ResultActions create(User user, String body) throws Exception {
        return mockMvc.perform(post("/v1/users")
                .header("Authorization", bearer(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions assignBranch(User user, User target, Branch branch, boolean canImport) throws Exception {
        return mockMvc.perform(put("/v1/users/" + target.getId() + "/branches")
                .header("Authorization", bearer(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content("[{\"branch_id\": %d, \"can_import\": %b}]".formatted(branch.getId(), canImport)));
    }
}
