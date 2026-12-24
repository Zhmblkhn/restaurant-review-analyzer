package kz.reviewlens.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import kz.reviewlens.ApiTest;
import kz.reviewlens.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class AnalyticsControllerTest extends ApiTest {

    @BeforeEach
    void addReviews() {
        long first = addReview(firstBranch, "r-1", 5);
        addAspect(first, "food", "positive");
        addAspect(first, "speed", "negative");
        long second = addReview(firstBranch, "r-2", 2);
        addAspect(second, "food", "negative");
        long third = addReview(firstBranch, "r-3", 4);
        addAspect(third, "food", "neutral");
        // not analyzed yet, counts only in review_count
        addReview(firstBranch, "r-4", 1);
        long other = addReview(secondBranch, "r-5", 4);
        addAspect(other, "food", "positive");
        addAspect(addReview(foreignBranch, "r-6", 1), "food", "negative");
        jdbc.update("update reviews set review_date = '2026-11-20' where id = ?", third);
    }

    @Test
    void countsAspectsOfSelectedBranch() throws Exception {
        getAs(owner, "/v1/analytics/aspects?branch_id=1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.review_count").value(4))
                .andExpect(jsonPath("$.analyzed_count").value(3))
                .andExpect(jsonPath("$.average_rating").value(3.0))
                .andExpect(jsonPath("$.aspects", hasSize(6)))
                .andExpect(jsonPath("$.aspects[0].code").value("food"))
                .andExpect(jsonPath("$.aspects[0].mentions").value(3))
                .andExpect(jsonPath("$.aspects[0].positive").value(1))
                .andExpect(jsonPath("$.aspects[0].neutral").value(1))
                .andExpect(jsonPath("$.aspects[0].negative").value(1))
                .andExpect(jsonPath("$.aspects[0].mention_share").value(1.0))
                .andExpect(jsonPath("$.aspects[0].negative_share").value(0.3333))
                .andExpect(jsonPath("$.aspects[5].code").value("speed"))
                .andExpect(jsonPath("$.aspects[5].negative_share").value(1.0));
    }

    @Test
    void notMentionedAspectHasNoNegativeShare() throws Exception {
        getAs(owner, "/v1/analytics/aspects")
                .andExpect(jsonPath("$.aspects[2].code").value("price"))
                .andExpect(jsonPath("$.aspects[2].mentions").value(0))
                .andExpect(jsonPath("$.aspects[2].mention_share").value(0.0))
                .andExpect(jsonPath("$.aspects[2].negative_share").isEmpty());
    }

    @Test
    void periodIncludesBothDays() throws Exception {
        getAs(owner, "/v1/analytics/aspects?branch_id=1&from=2026-11-20&to=2026-11-20")
                .andExpect(jsonPath("$.from").value("2026-11-20"))
                .andExpect(jsonPath("$.review_count").value(1))
                .andExpect(jsonPath("$.aspects[0].neutral").value(1));
        getAs(owner, "/v1/analytics/aspects?branch_id=1&to=2026-11-19")
                .andExpect(jsonPath("$.review_count").value(3));
    }

    @Test
    void emptyPeriodHasNoShares() throws Exception {
        getAs(owner, "/v1/analytics/aspects?from=2030-01-01")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.review_count").value(0))
                .andExpect(jsonPath("$.average_rating").isEmpty())
                .andExpect(jsonPath("$.aspects[0].mention_share").isEmpty());
    }

    @Test
    void comparesBranchesInRequestedOrder() throws Exception {
        getAs(owner, "/v1/analytics/compare?branch_id=2&branch_id=1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].branch_name").value("Saryarka"))
                .andExpect(jsonPath("$[0].analytics.aspects[0].negative_share").value(0.0))
                .andExpect(jsonPath("$[1].analytics.aspects[0].negative_share").value(0.3333));
    }

    @Test
    void comparisonNeedsTwoDifferentBranches() throws Exception {
        getAs(owner, "/v1/analytics/compare?branch_id=1").andExpect(status().isBadRequest());
        getAs(owner, "/v1/analytics/compare?branch_id=1&branch_id=1").andExpect(status().isBadRequest());
        getAs(owner, "/v1/analytics/compare?branch_id=1&branch_id=3").andExpect(status().isForbidden());
    }

    @Test
    void accessIsLimitedByRole() throws Exception {
        getAs(manager, "/v1/analytics/aspects").andExpect(jsonPath("$.review_count").value(4));
        getAs(manager, "/v1/analytics/aspects?branch_id=2").andExpect(status().isForbidden());
        getAs(manager, "/v1/analytics/compare?branch_id=1&branch_id=2").andExpect(status().isForbidden());
        getAs(administrator, "/v1/analytics/aspects").andExpect(status().isForbidden());
    }

    private ResultActions getAs(User user, String url) throws Exception {
        return mockMvc.perform(get(url).header("Authorization", bearer(user)));
    }
}
