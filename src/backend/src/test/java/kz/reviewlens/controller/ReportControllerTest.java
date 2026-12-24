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

class ReportControllerTest extends ApiTest {

    @BeforeEach
    void addReviews() {
        long slow = addReview(firstBranch, "slow", 2);
        addAspect(slow, "speed", "negative");
        long tasty = addReview(firstBranch, "tasty", 5);
        addAspect(tasty, "food", "positive");
        addAspect(addReview(secondBranch, "other", 1), "price", "negative");
    }

    @Test
    void reportHasAllPartsOfOneBranch() throws Exception {
        getAs(owner, "/v1/branches/" + firstBranch.getId() + "/report?from=2026-10-01&to=2026-10-31")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branch.name").value("Mangilik El"))
                .andExpect(jsonPath("$.branch.external_code").value("BR-1"))
                .andExpect(jsonPath("$.from").value("2026-10-01"))
                .andExpect(jsonPath("$.generated_at").isNotEmpty())
                .andExpect(jsonPath("$.summary.review_count").value(2))
                .andExpect(jsonPath("$.summary.negative").value(1))
                .andExpect(jsonPath("$.trend.interval").value("day"))
                .andExpect(jsonPath("$.trend.points", hasSize(31)))
                .andExpect(jsonPath("$.weak_points", hasSize(2)))
                .andExpect(jsonPath("$.weak_points[0].code").value("speed"))
                .andExpect(jsonPath("$.weak_points[0].examples[0].text").value("Отзыв slow"));
    }

    @Test
    void longPeriodIsShownByWeeksOrMonths() throws Exception {
        String url = "/v1/branches/" + firstBranch.getId() + "/report";
        getAs(owner, url + "?from=2026-01-01&to=2026-12-31").andExpect(jsonPath("$.trend.interval").value("week"));
        getAs(owner, url + "?from=2025-01-01&to=2026-12-31").andExpect(jsonPath("$.trend.interval").value("month"));
        getAs(owner, url).andExpect(jsonPath("$.trend.interval").value("month"));
    }

    @Test
    void emptyPeriodGivesEmptyReport() throws Exception {
        getAs(manager, "/v1/branches/" + firstBranch.getId() + "/report?from=2025-01-01&to=2025-01-31")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.review_count").value(0))
                .andExpect(jsonPath("$.trend.points", hasSize(31)))
                .andExpect(jsonPath("$.weak_points", hasSize(0)));
    }

    @Test
    void reportNeedsAccessToBranch() throws Exception {
        getAs(manager, "/v1/branches/" + secondBranch.getId() + "/report").andExpect(status().isForbidden());
        getAs(owner, "/v1/branches/" + foreignBranch.getId() + "/report").andExpect(status().isForbidden());
        getAs(administrator, "/v1/branches/" + firstBranch.getId() + "/report").andExpect(status().isForbidden());
        getAs(owner, "/v1/branches/" + firstBranch.getId() + "/report?from=2026-02-01&to=2026-01-01")
                .andExpect(status().isBadRequest());
    }

    private ResultActions getAs(User user, String url) throws Exception {
        return mockMvc.perform(get(url).header("Authorization", bearer(user)));
    }
}
