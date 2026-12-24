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

class SentimentAnalyticsTest extends ApiTest {

    private long negativeReview;

    @BeforeEach
    void addReviews() {
        // one positive and one negative aspect, the tone is neutral
        long mixed = addReview(firstBranch, "r-1", 5);
        addAspect(mixed, "food", "positive");
        addAspect(mixed, "speed", "negative");
        negativeReview = addReview(firstBranch, "r-2", 2);
        addAspect(negativeReview, "food", "negative");
        long late = addReview(firstBranch, "r-3", 4);
        addAspect(late, "service", "positive");
        jdbc.update("update reviews set review_date = '2026-11-20' where id = ?", late);
        // not analyzed yet
        addReview(firstBranch, "r-4", 1);
        addAspect(addReview(foreignBranch, "r-5", 1), "food", "negative");
    }

    @Test
    void summaryCountsToneOfReviews() throws Exception {
        getAs(owner, "/v1/analytics/summary?branch_id=" + firstBranch.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.review_count").value(4))
                .andExpect(jsonPath("$.analyzed_count").value(3))
                .andExpect(jsonPath("$.average_rating").value(3.0))
                .andExpect(jsonPath("$.positive").value(1))
                .andExpect(jsonPath("$.neutral").value(1))
                .andExpect(jsonPath("$.negative").value(1))
                .andExpect(jsonPath("$.negative_share").value(0.3333));
    }

    @Test
    void toneFromModelIsUsedFirst() throws Exception {
        jdbc.update("update analyses set overall_polarity = 'positive' where review_id = ?", negativeReview);

        getAs(owner, "/v1/analytics/summary?branch_id=" + firstBranch.getId())
                .andExpect(jsonPath("$.positive").value(2))
                .andExpect(jsonPath("$.negative").value(0));
    }

    @Test
    void emptyPeriodHasZerosAndNoShares() throws Exception {
        getAs(manager, "/v1/analytics/summary?from=2025-01-01&to=2025-01-31")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.review_count").value(0))
                .andExpect(jsonPath("$.positive").value(0))
                .andExpect(jsonPath("$.average_rating").isEmpty())
                .andExpect(jsonPath("$.positive_share").isEmpty());
    }

    @Test
    void trendByMonthGoesFromFirstToLastReview() throws Exception {
        getAs(owner, "/v1/analytics/trend?interval=month&branch_id=" + firstBranch.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interval").value("month"))
                .andExpect(jsonPath("$.from").value("2026-10-01"))
                .andExpect(jsonPath("$.points", hasSize(2)))
                .andExpect(jsonPath("$.points[0].period_start").value("2026-10-01"))
                .andExpect(jsonPath("$.points[0].review_count").value(3))
                .andExpect(jsonPath("$.points[0].negative").value(1))
                .andExpect(jsonPath("$.points[1].period_start").value("2026-11-01"))
                .andExpect(jsonPath("$.points[1].positive").value(1));
    }

    @Test
    void weeksWithoutReviewsHaveZeros() throws Exception {
        // 1 October 2026 is a Thursday, its week starts on Monday 28 September
        getAs(manager, "/v1/analytics/trend?from=2026-10-01&to=2026-10-20")
                .andExpect(jsonPath("$.interval").value("week"))
                .andExpect(jsonPath("$.points", hasSize(4)))
                .andExpect(jsonPath("$.points[0].period_start").value("2026-09-28"))
                .andExpect(jsonPath("$.points[0].review_count").value(3))
                .andExpect(jsonPath("$.points[1].review_count").value(0))
                .andExpect(jsonPath("$.points[1].average_rating").isEmpty());
    }

    @Test
    void trendWithoutReviewsIsEmpty() throws Exception {
        getAs(owner, "/v1/analytics/trend?branch_id=" + secondBranch.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points", hasSize(0)));
    }

    @Test
    void wrongTrendRequestIsRejected() throws Exception {
        getAs(owner, "/v1/analytics/trend?interval=year").andExpect(status().isBadRequest());
        getAs(owner, "/v1/analytics/trend?interval=day&from=2020-01-01&to=2026-01-01")
                .andExpect(status().isBadRequest());
        getAs(owner, "/v1/analytics/trend?from=2026-02-01&to=2026-01-01").andExpect(status().isBadRequest());
    }

    @Test
    void accessIsLimitedByRole() throws Exception {
        getAs(manager, "/v1/analytics/summary?branch_id=" + secondBranch.getId()).andExpect(status().isForbidden());
        getAs(owner, "/v1/analytics/trend?branch_id=" + foreignBranch.getId()).andExpect(status().isForbidden());
        getAs(administrator, "/v1/analytics/summary").andExpect(status().isForbidden());
    }

    private ResultActions getAs(User user, String url) throws Exception {
        return mockMvc.perform(get(url).header("Authorization", bearer(user)));
    }
}
