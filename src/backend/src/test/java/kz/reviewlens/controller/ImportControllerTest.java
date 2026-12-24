package kz.reviewlens.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import kz.reviewlens.ApiTest;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

class ImportControllerTest extends ApiTest {

    private static final String HEADER =
            "branch_external_id,source_platform,review_external_id,review_date,text,rating,language\n";
    private static final String TWO_REVIEWS = HEADER
            + "BR-1,2gis,r-1,2026-10-01,Вкусно,5,ru\n"
            + "BR-1,google,,2026-10-02,Қызмет жақсы,4,kk\n";

    @Test
    void savesValidRowsAndReportsOthers() throws Exception {
        upload(owner, firstBranch, TWO_REVIEWS + "BR-1,2gis,r-3,2026-10-03,Дорого,9,ru\n")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.accepted").value(2))
                .andExpect(jsonPath("$.rejected").value(1))
                .andExpect(jsonPath("$.errors[0].row_number").value(4))
                .andExpect(jsonPath("$.errors[0].reason").value("rating must be a number from 1 to 5"));

        assertThat(countReviews()).isEqualTo(2);
    }

    @Test
    void secondImportOfTheSameFileAddsNothing() throws Exception {
        upload(owner, firstBranch, TWO_REVIEWS).andExpect(jsonPath("$.accepted").value(2));

        upload(owner, firstBranch, TWO_REVIEWS)
                .andExpect(jsonPath("$.accepted").value(0))
                .andExpect(jsonPath("$.duplicates").value(2))
                .andExpect(jsonPath("$.rejected").value(0));
        assertThat(countReviews()).isEqualTo(2);
    }

    @Test
    void duplicatesInsideOneFileAreSkipped() throws Exception {
        upload(owner, firstBranch, TWO_REVIEWS + "BR-1,google,,2026-10-02,  қызмет   ЖАҚСЫ ,4,kk\n")
                .andExpect(jsonPath("$.accepted").value(2))
                .andExpect(jsonPath("$.duplicates").value(1));
    }

    @Test
    void sameTextOnAnotherDayIsNotDuplicate() throws Exception {
        upload(owner, firstBranch, TWO_REVIEWS + "BR-1,google,,2026-10-05,Қызмет жақсы,4,kk\n")
                .andExpect(jsonPath("$.accepted").value(3));
    }

    @Test
    void reviewWithoutTextIsNotSentToAnalysis() throws Exception {
        upload(owner, firstBranch, HEADER + "BR-1,2gis,r-1,2026-10-01,,5,\n")
                .andExpect(jsonPath("$.accepted").value(1));

        assertThat(jdbc.queryForObject("select processing_status from reviews", String.class)).isEqualTo("skipped");
    }

    @Test
    void exampleFromDocumentationIsValid() throws Exception {
        firstBranch.setExternalCode("BR-001");
        branches.save(firstBranch);

        upload(owner, firstBranch, Files.readString(Path.of("../../docs/examples/reviews.csv")))
                .andExpect(jsonPath("$.accepted").value(4))
                .andExpect(jsonPath("$.rejected").value(0));
    }

    @Test
    void wrongFileIsRejectedCompletely() throws Exception {
        upload(owner, firstBranch, "a,b\n1,2\n")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void fileAndBranchAreRequired() throws Exception {
        mockMvc.perform(multipart("/v1/import-jobs").header("Authorization", bearer(owner)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void importNeedsAccessToBranch() throws Exception {
        upload(owner, foreignBranch, TWO_REVIEWS).andExpect(status().isForbidden());
        upload(manager, secondBranch, TWO_REVIEWS).andExpect(status().isForbidden());
        upload(manager, firstBranch, TWO_REVIEWS).andExpect(status().isForbidden());
        assertThat(countReviews()).isZero();

        assign(firstBranch, true);

        upload(manager, firstBranch, TWO_REVIEWS).andExpect(status().isOk());
    }

    private ResultActions upload(User user, Branch branch, String content) throws Exception {
        MockMultipartFile file =
                new MockMultipartFile("file", "reviews.csv", "text/csv", content.getBytes(StandardCharsets.UTF_8));
        return mockMvc.perform(multipart("/v1/import-jobs")
                .file(file)
                .param("branch_id", branch.getId().toString())
                .header("Authorization", bearer(user)));
    }

    private int countReviews() {
        return jdbc.queryForObject("select count(*) from reviews", Integer.class);
    }
}
