package kz.reviewlens.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import kz.reviewlens.ApiTest;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class BranchControllerTest extends ApiTest {

    private static final String NEW_BRANCH = """
            {"external_code": "BR-3", "name": "Turan", "address": "Turan ave. 37",
             "latitude": 51.1334, "longitude": 71.4035}
            """;

    @Test
    void listDependsOnRole() throws Exception {
        getAs(owner, "/v1/branches")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].external_code").value("BR-1"))
                .andExpect(jsonPath("$[0].status").value("active"));
        getAs(manager, "/v1/branches").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void managerCannotOpenOtherBranchByChangingId() throws Exception {
        getAs(manager, "/v1/branches/" + firstBranch.getId()).andExpect(status().isOk());
        getAs(manager, "/v1/branches/" + secondBranch.getId()).andExpect(status().isForbidden());
        getAs(owner, "/v1/branches/" + foreignBranch.getId()).andExpect(status().isForbidden());
    }

    @Test
    void ownerAddsAndArchivesBranch() throws Exception {
        createAs(owner, NEW_BRANCH)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.latitude").value(51.1334));

        updateAs(administrator, secondBranch, """
                {"external_code": "BR-2", "name": "Saryarka", "address": "New address", "status": "archived"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").value("New address"))
                .andExpect(jsonPath("$.status").value("archived"));
    }

    @Test
    void deleteArchivesBranchAndKeepsReviews() throws Exception {
        addReview(secondBranch, "r-1", 4);

        deleteAs(owner, secondBranch).andExpect(status().isNoContent());

        getAs(owner, "/v1/branches/" + secondBranch.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("archived"));
        assertThat(jdbc.queryForObject("select count(*) from reviews", Integer.class)).isOne();
    }

    @Test
    void sourceIdsAreSavedAndReplaced() throws Exception {
        createAs(owner, NEW_BRANCH.replace("}", """
                , "sources": [{"platform": "google", "external_id": "ChIJ-turan"},
                              {"platform": "2gis", "external_id": " 70000001 "}]}
                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sources", hasSize(2)))
                .andExpect(jsonPath("$.sources[0].platform").value("2gis"))
                .andExpect(jsonPath("$.sources[0].external_id").value("70000001"));

        updateAs(owner, firstBranch, """
                {"external_code": "BR-1", "name": "Mangilik El", "address": "Mangilik El ave. 5",
                 "sources": [{"platform": "2gis", "external_id": "70000002"}]}
                """)
                .andExpect(jsonPath("$.sources", hasSize(1)));
        // without sources in the request the saved ids stay
        updateAs(owner, firstBranch, """
                {"external_code": "BR-1", "name": "Mangilik El", "address": "Mangilik El ave. 5"}
                """)
                .andExpect(jsonPath("$.sources[0].external_id").value("70000002"));
        updateAs(owner, firstBranch, """
                {"external_code": "BR-1", "name": "Mangilik El", "address": "Mangilik El ave. 5", "sources": []}
                """)
                .andExpect(jsonPath("$.sources", hasSize(0)));
    }

    @Test
    void platformCanBeListedOnce() throws Exception {
        createAs(owner, NEW_BRANCH.replace("}", """
                , "sources": [{"platform": "2gis", "external_id": "1"}, {"platform": "2gis", "external_id": "2"}]}
                """))
                .andExpect(status().isBadRequest());
        createAs(owner, NEW_BRANCH.replace("}", ", \"sources\": [{\"platform\": \"2gis\", \"external_id\": \" \"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void managerCannotChangeBranches() throws Exception {
        createAs(manager, NEW_BRANCH).andExpect(status().isForbidden());
        updateAs(manager, firstBranch, NEW_BRANCH).andExpect(status().isForbidden());
        deleteAs(manager, firstBranch).andExpect(status().isForbidden());
        deleteAs(owner, foreignBranch).andExpect(status().isForbidden());
    }

    @Test
    void foreignBranchCannotBeUpdated() throws Exception {
        updateAs(owner, foreignBranch, NEW_BRANCH).andExpect(status().isForbidden());
    }

    @Test
    void repeatedCodeIsConflict() throws Exception {
        createAs(owner, NEW_BRANCH.replace("BR-3", "BR-1")).andExpect(status().isConflict());
        updateAs(owner, secondBranch, NEW_BRANCH.replace("BR-3", "BR-1")).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"name\": \"Turan\", \"address\": \"Turan ave. 37\"}",
        "{\"external_code\": \"BR-3\", \"name\": \"Turan\", \"address\": \"A\", \"latitude\": 51.1}",
        "{\"external_code\": \"BR-3\", \"name\": \"Turan\", \"address\": \"A\", \"latitude\": 91, \"longitude\": 71}",
        "{\"external_code\": \"BR-3\", \"name\": \"Turan\", \"address\": \"A\", \"status\": \"closed\"}",
        "not json"
    })
    void wrongRequestIsRejected(String body) throws Exception {
        createAs(owner, body).andExpect(status().isBadRequest());
    }

    @Test
    void mapShowsActiveBranchesWithCoordinates() throws Exception {
        setCoordinates(firstBranch);
        long good = addReview(firstBranch, "r-1", 5);
        long bad = addReview(firstBranch, "r-2", 2);
        addReview(firstBranch, "r-3", 2);
        addAspect(good, "food", "positive");
        addAspect(bad, "food", "positive");
        addAspect(bad, "speed", "negative");

        getAs(owner, "/v1/branches/map")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(firstBranch.getId()))
                .andExpect(jsonPath("$[0].review_count").value(3))
                .andExpect(jsonPath("$[0].average_rating").value(3.0))
                .andExpect(jsonPath("$[0].negative_share").value(0.5));
    }

    @Test
    void mapWithoutReviewsHasEmptyIndicators() throws Exception {
        setCoordinates(firstBranch);

        getAs(manager, "/v1/branches/map")
                .andExpect(jsonPath("$[0].review_count").value(0))
                .andExpect(jsonPath("$[0].average_rating").isEmpty())
                .andExpect(jsonPath("$[0].negative_share").isEmpty());
    }

    @Test
    void mapIsClosedForAdministrator() throws Exception {
        getAs(administrator, "/v1/branches/map").andExpect(status().isForbidden());
    }

    private void setCoordinates(Branch branch) {
        branch.setLatitude(new BigDecimal("51.1019"));
        branch.setLongitude(new BigDecimal("71.4286"));
        branches.save(branch);
    }

    private ResultActions getAs(User user, String url) throws Exception {
        return mockMvc.perform(get(url).header("Authorization", bearer(user)));
    }

    private ResultActions createAs(User user, String body) throws Exception {
        return mockMvc.perform(post("/v1/branches")
                .header("Authorization", bearer(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions deleteAs(User user, Branch branch) throws Exception {
        return mockMvc.perform(delete("/v1/branches/" + branch.getId()).header("Authorization", bearer(user)));
    }

    private ResultActions updateAs(User user, Branch branch, String body) throws Exception {
        return mockMvc.perform(put("/v1/branches/" + branch.getId())
                .header("Authorization", bearer(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
