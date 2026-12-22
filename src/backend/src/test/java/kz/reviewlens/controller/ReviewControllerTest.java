package kz.reviewlens.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.List;
import kz.reviewlens.ApiTest;
import kz.reviewlens.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

class ReviewControllerTest extends ApiTest {

    @BeforeEach
    void addReviews() {
        long first = addReview(firstBranch, "first", 5);
        addAspect(first, "food", "positive");
        addAspect(first, "speed", "negative");
        long second = addReview(firstBranch, "second", 2);
        addAspect(second, "food", "negative");
        jdbc.update("update reviews set language = 'mixed_ru_kk', review_date = '2026-11-15' where id = ?", second);
        addReview(secondBranch, "third", 3);
        addReview(foreignBranch, "foreign", 1);
    }

    @Test
    void newestReviewsAreFirst() throws Exception {
        getReviews(owner, "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.items[0].external_id").value("second"))
                .andExpect(jsonPath("$.items[0].platform").value("2gis"))
                .andExpect(jsonPath("$.items[0].language").value("mixed_ru_kk"))
                .andExpect(jsonPath("$.items[0].review_date").value("2026-11-15"))
                .andExpect(jsonPath("$.items[0].model_version").value("test-1"))
                .andExpect(jsonPath("$.items[0].aspects[0].code").value("food"))
                .andExpect(jsonPath("$.items[0].aspects[0].polarity").value("negative"))
                .andExpect(jsonPath("$.items[0].aspects[0].confidence").value(0.9));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "language=mixed_ru_kk | second",
        "platform=2gis&branch_id=1 | second,first",
        "platform=google | ''",
        "from=2026-11-01 | second",
        "to=2026-10-01 | third,first",
        "from=2026-10-01&to=2026-10-01&branch_id=1 | first",
        "aspect=food | second,first",
        "polarity=negative | second,first",
        "aspect=food&polarity=negative | second",
        "aspect=speed&polarity=positive | ''",
        "aspect=food&language=ru | first",
        "branch_id=1&branch_id=2 | second,third,first",
    })
    void filtersWorkTogether(String query, String expected) throws Exception {
        String body = getReviews(owner, query).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        List<String> found = JsonPath.read(body, "$.items[*].external_id");
        assertThat(String.join(",", found)).isEqualTo(expected);
        assertThat(JsonPath.<Integer>read(body, "$.total")).isEqualTo(found.size());
    }

    @Test
    void onlyLatestAnalysisIsUsed() throws Exception {
        jdbc.update("insert into analyses (review_id, model_version) select id, 'test-2' from reviews"
                + " where external_id = 'second'");

        getReviews(owner, "aspect=food&polarity=negative").andExpect(jsonPath("$.total").value(0));
        getReviews(owner, "language=mixed_ru_kk")
                .andExpect(jsonPath("$.items[0].model_version").value("test-2"))
                .andExpect(jsonPath("$.items[0].aspects").isEmpty());
    }

    @Test
    void pagesDoNotOverlap() throws Exception {
        getReviews(owner, "size=2&page=0").andExpect(jsonPath("$.items.length()").value(2));
        getReviews(owner, "size=2&page=1")
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].external_id").value("first"))
                .andExpect(jsonPath("$.total").value(3));
    }

    @ParameterizedTest
    @ValueSource(strings = {"language=en", "aspect=music", "from=01.10.2026", "from=2026-11-01&to=2026-10-01",
        "size=0", "size=101", "page=-1", "branch_id=abc"})
    void wrongFilterIsRejected(String query) throws Exception {
        getReviews(owner, query).andExpect(status().isBadRequest());
    }

    @Test
    void accessIsLimitedByRole() throws Exception {
        getReviews(manager, "").andExpect(jsonPath("$.total").value(2));
        getReviews(manager, "branch_id=2").andExpect(status().isForbidden());
        getReviews(owner, "branch_id=3").andExpect(status().isForbidden());
        getReviews(administrator, "").andExpect(status().isForbidden());
        mockMvc.perform(get("/v1/reviews/export").header("Authorization", bearer(administrator)))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerWithoutBranchesGetsEmptyResult() throws Exception {
        manager.getBranches().clear();
        users.save(manager);

        getReviews(manager, "").andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void exportUsesTheSameFilters() throws Exception {
        jdbc.update("update reviews set text = '=1+1, \"тест\"' where external_id = 'second'");

        String csv = mockMvc.perform(get("/v1/reviews/export?aspect=food&from=2026-11-01&to=2026-11-30")
                        .header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("reviews_2026-11-01_2026-11-30.csv")))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(csv.lines()).containsExactly(
                "\uFEFFbranch_external_id,branch_name,source_platform,review_external_id,review_date,language,rating,"
                        + "text,model_version,food,service,price,atmosphere,cleanliness,speed",
                "BR-1,Mangilik El,2gis,second,2026-11-15,mixed_ru_kk,2.0,\"'=1+1, \"\"тест\"\"\",test-1,"
                        + "negative,,,,,");
    }

    private ResultActions getReviews(User user, String query) throws Exception {
        return mockMvc.perform(get("/v1/reviews?" + query).header("Authorization", bearer(user)));
    }
}
