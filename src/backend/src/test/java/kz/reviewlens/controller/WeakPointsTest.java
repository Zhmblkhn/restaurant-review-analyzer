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

class WeakPointsTest extends ApiTest {

    @BeforeEach
    void addReviews() {
        // speed: 2 of 2 mentions are negative, food: 1 of 3, service: 0 of 1
        for (int i = 1; i <= 2; i++) {
            long review = addReview(firstBranch, "slow-" + i, 2);
            addAspect(review, "speed", "negative");
            addAspect(review, "food", i == 1 ? "negative" : "positive");
            jdbc.update("update reviews set review_date = date '2026-10-01' + ? where id = ?", i, review);
        }
        addAspect(addReview(firstBranch, "good", 5), "food", "positive");
        addAspect(addReview(firstBranch, "kind", 5), "service", "positive");
        addAspect(addReview(foreignBranch, "foreign", 1), "price", "negative");
    }

    @Test
    void aspectsGoFromWeakestToStrongest() throws Exception {
        getAs(owner, "/v1/analytics/weak-points?branch_id=" + firstBranch.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].code").value("speed"))
                .andExpect(jsonPath("$[0].negative").value(2))
                .andExpect(jsonPath("$[0].negative_share").value(1.0))
                .andExpect(jsonPath("$[0].few_mentions").value(true))
                .andExpect(jsonPath("$[1].code").value("food"))
                .andExpect(jsonPath("$[1].mentions").value(3))
                .andExpect(jsonPath("$[2].code").value("service"))
                .andExpect(jsonPath("$[2].examples", hasSize(0)));
    }

    @Test
    void examplesAreNewestNegativeReviews() throws Exception {
        getAs(manager, "/v1/analytics/weak-points?examples=1")
                .andExpect(jsonPath("$[0].examples", hasSize(1)))
                .andExpect(jsonPath("$[0].examples[0].text").value("Отзыв slow-2"))
                .andExpect(jsonPath("$[0].examples[0].review_date").value("2026-10-03"))
                .andExpect(jsonPath("$[0].examples[0].platform").value("2gis"))
                .andExpect(jsonPath("$[0].examples[0].rating").value(2))
                .andExpect(jsonPath("$[1].examples[0].text").value("Отзыв slow-1"));
    }

    @Test
    void emptyPeriodHasNoWeakPoints() throws Exception {
        getAs(owner, "/v1/analytics/weak-points?from=2025-01-01&to=2025-12-31")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void wrongRequestIsRejected() throws Exception {
        getAs(owner, "/v1/analytics/weak-points?examples=11").andExpect(status().isBadRequest());
        getAs(owner, "/v1/analytics/weak-points?examples=-1").andExpect(status().isBadRequest());
        getAs(manager, "/v1/analytics/weak-points?branch_id=" + secondBranch.getId())
                .andExpect(status().isForbidden());
        getAs(administrator, "/v1/analytics/weak-points").andExpect(status().isForbidden());
    }

    private ResultActions getAs(User user, String url) throws Exception {
        return mockMvc.perform(get(url).header("Authorization", bearer(user)));
    }
}
