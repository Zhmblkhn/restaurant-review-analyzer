package kz.reviewlens.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import kz.reviewlens.ApiTest;
import kz.reviewlens.importer.ImportWorker;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

class ImportControllerTest extends ApiTest {

    private static final String HEADER =
            "branch_external_id,source_platform,review_external_id,review_date,text,rating,language\n";
    private static final String TWO_REVIEWS = HEADER
            + "BR-1,2gis,r-1,2026-10-01,Вкусно,5,ru\n"
            + "BR-1,google,,2026-10-02,Қызмет жақсы,4,kk\n";
    private static final String WRONG_ROW = "BR-1,2gis,r-3,2026-10-03,Дорого,9,ru\n";

    @Autowired
    private ImportWorker worker;

    @Test
    void uploadIsQueuedAndDoneInBackground() throws Exception {
        upload(owner, firstBranch, TWO_REVIEWS)
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", "/v1/import-jobs/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("queued"));
        assertThat(countReviews()).isZero();

        worker.processQueue();

        getJob(owner, 1)
                .andExpect(jsonPath("$.status").value("completed"))
                .andExpect(jsonPath("$.file_name").value("reviews.csv"))
                .andExpect(jsonPath("$.accepted").value(2))
                .andExpect(jsonPath("$.finished_at").isNotEmpty())
                .andExpect(jsonPath("$.errors").isEmpty());
        assertThat(countReviews()).isEqualTo(2);
        assertThat(count("import_files")).isZero();
    }

    @Test
    void jobShowsAnalysisOfItsReviews() throws Exception {
        upload(owner, firstBranch, TWO_REVIEWS).andExpect(status().isAccepted());
        getJob(owner, 1).andExpect(jsonPath("$.analysis").isEmpty());
        worker.processQueue();

        getJob(owner, 1)
                .andExpect(jsonPath("$.analysis.pending").value(2))
                .andExpect(jsonPath("$.analysis.finished").value(false));

        jdbc.update("update reviews set processing_status = 'analyzed' where external_id = 'r-1'");
        jdbc.update("update reviews set processing_status = 'failed' where external_id is null");

        getJob(owner, 1)
                .andExpect(jsonPath("$.analysis.pending").value(0))
                .andExpect(jsonPath("$.analysis.analyzed").value(1))
                .andExpect(jsonPath("$.analysis.failed").value(1))
                .andExpect(jsonPath("$.analysis.finished").value(true));
    }

    @Test
    void repeatedImportHasNothingToAnalyze() throws Exception {
        runImport(TWO_REVIEWS);
        runImport(TWO_REVIEWS)
                .andExpect(jsonPath("$.accepted").value(0))
                .andExpect(jsonPath("$.analysis.pending").value(0))
                .andExpect(jsonPath("$.analysis.finished").value(true));

        mockMvc.perform(get("/v1/import-jobs?branch_id=" + firstBranch.getId()).header("Authorization", bearer(owner)))
                .andExpect(jsonPath("$[0].analysis.pending").value(0))
                .andExpect(jsonPath("$[1].analysis.pending").value(2));
    }

    @Test
    void savesValidRowsAndReportsOthers() throws Exception {
        runImport(TWO_REVIEWS + WRONG_ROW)
                .andExpect(jsonPath("$.status").value("completed_with_errors"))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.accepted").value(2))
                .andExpect(jsonPath("$.rejected").value(1))
                .andExpect(jsonPath("$.errors[0].row_number").value(4))
                .andExpect(jsonPath("$.errors[0].reason").value("rating must be a number from 1 to 5"));
        assertThat(countReviews()).isEqualTo(2);
    }

    @Test
    void errorReportCanBeDownloaded() throws Exception {
        runImport(TWO_REVIEWS + WRONG_ROW);

        mockMvc.perform(get("/v1/import-jobs/1/errors").header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", containsString("import-1-errors.csv")))
                .andExpect(content().string("\uFEFFrow_number,reason\r\n4,rating must be a number from 1 to 5\r\n"));
    }

    @Test
    void secondImportOfTheSameFileAddsNothing() throws Exception {
        runImport(TWO_REVIEWS).andExpect(jsonPath("$.accepted").value(2));

        runImport(TWO_REVIEWS)
                .andExpect(jsonPath("$.status").value("completed"))
                .andExpect(jsonPath("$.accepted").value(0))
                .andExpect(jsonPath("$.duplicates").value(2))
                .andExpect(jsonPath("$.rejected").value(0));
        assertThat(countReviews()).isEqualTo(2);
    }

    @Test
    void duplicatesInsideOneFileAreSkipped() throws Exception {
        runImport(TWO_REVIEWS + "BR-1,google,,2026-10-02,  қызмет   ЖАҚСЫ ,4,kk\n")
                .andExpect(jsonPath("$.accepted").value(2))
                .andExpect(jsonPath("$.duplicates").value(1));
    }

    @Test
    void sameTextOnAnotherDayIsNotDuplicate() throws Exception {
        runImport(TWO_REVIEWS + "BR-1,google,,2026-10-05,Қызмет жақсы,4,kk\n")
                .andExpect(jsonPath("$.accepted").value(3));
    }

    @Test
    void reviewWithoutTextIsNotSentToAnalysis() throws Exception {
        runImport(HEADER + "BR-1,2gis,r-1,2026-10-01,,5,\n").andExpect(jsonPath("$.accepted").value(1));

        assertThat(jdbc.queryForObject("select processing_status from reviews", String.class)).isEqualTo("skipped");
    }

    @Test
    void exampleFromDocumentationIsValid() throws Exception {
        firstBranch.setExternalCode("BR-001");
        branches.save(firstBranch);

        runImport(Files.readString(Path.of("../../docs/examples/reviews.csv")))
                .andExpect(jsonPath("$.accepted").value(4))
                .andExpect(jsonPath("$.rejected").value(0));
    }

    @Test
    void failedJobLeavesNoData() throws Exception {
        jdbc.execute("alter table reviews add constraint break_import check (text <> 'Қызмет жақсы')");
        try {
            runImport(TWO_REVIEWS)
                    .andExpect(jsonPath("$.status").value("failed"))
                    .andExpect(jsonPath("$.accepted").value(0))
                    .andExpect(jsonPath("$.failure_reason", containsString("nothing was imported")));
            assertThat(countReviews()).isZero();
            assertThat(count("sources")).isZero();
        } finally {
            jdbc.execute("alter table reviews drop constraint break_import");
        }
    }

    @Test
    void interruptedJobStartsAgain() throws Exception {
        upload(owner, firstBranch, TWO_REVIEWS);
        jdbc.update("update import_jobs set status = 'running'");
        worker.processQueue();
        assertThat(countReviews()).isZero();

        worker.requeueInterrupted();
        worker.processQueue();

        getJob(owner, 1).andExpect(jsonPath("$.status").value("completed"));
    }

    @Test
    void wrongFileIsRejectedAtOnce() throws Exception {
        upload(owner, firstBranch, "a,b\n1,2\n")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
        assertThat(count("import_jobs")).isZero();
    }

    @Test
    void fileAndBranchAreRequired() throws Exception {
        mockMvc.perform(multipart("/v1/import-jobs").header("Authorization", bearer(owner)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listShowsNewestFirst() throws Exception {
        upload(owner, firstBranch, TWO_REVIEWS);
        upload(owner, firstBranch, TWO_REVIEWS);

        mockMvc.perform(get("/v1/import-jobs")
                        .param("branch_id", firstBranch.getId().toString())
                        .header("Authorization", bearer(administrator)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[1].id").value(1));
    }

    @Test
    void importNeedsAccessToBranch() throws Exception {
        upload(owner, foreignBranch, TWO_REVIEWS).andExpect(status().isForbidden());
        upload(manager, secondBranch, TWO_REVIEWS).andExpect(status().isForbidden());
        upload(manager, firstBranch, TWO_REVIEWS).andExpect(status().isForbidden());
        upload(owner, firstBranch, TWO_REVIEWS).andExpect(status().isAccepted());
        getJob(manager, 1).andExpect(status().isForbidden());

        assign(firstBranch, true);

        upload(manager, firstBranch, TWO_REVIEWS).andExpect(status().isAccepted());
        getJob(manager, 1).andExpect(status().isOk());

        assign(secondBranch, true);

        getJob(manager, 1).andExpect(status().isForbidden());
    }

    private ResultActions runImport(String content) throws Exception {
        upload(owner, firstBranch, content).andExpect(status().isAccepted());
        worker.processQueue();
        return getJob(owner, count("import_jobs"));
    }

    private ResultActions upload(User user, Branch branch, String content) throws Exception {
        MockMultipartFile file =
                new MockMultipartFile("file", "reviews.csv", "text/csv", content.getBytes(StandardCharsets.UTF_8));
        return mockMvc.perform(multipart("/v1/import-jobs")
                .file(file)
                .param("branch_id", branch.getId().toString())
                .header("Authorization", bearer(user)));
    }

    private ResultActions getJob(User user, int id) throws Exception {
        return mockMvc.perform(get("/v1/import-jobs/" + id).header("Authorization", bearer(user)));
    }

    private int countReviews() {
        return count("reviews");
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
