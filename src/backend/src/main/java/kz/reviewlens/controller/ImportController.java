package kz.reviewlens.controller;

import java.net.URI;
import java.util.List;
import kz.reviewlens.dto.ImportJobDetailsResponse;
import kz.reviewlens.dto.ImportJobResponse;
import kz.reviewlens.security.CurrentUser;
import kz.reviewlens.service.ImportService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/v1/import-jobs")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    @PostMapping
    public ResponseEntity<ImportJobResponse> upload(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam("branch_id") Long branchId,
            @RequestParam MultipartFile file) {
        ImportJobResponse job = importService.createJob(user, branchId, file);
        return ResponseEntity.accepted().location(URI.create("/v1/import-jobs/" + job.id())).body(job);
    }

    @GetMapping
    public List<ImportJobResponse> list(
            @AuthenticationPrincipal CurrentUser user, @RequestParam("branch_id") Long branchId) {
        return importService.getJobs(user, branchId);
    }

    @GetMapping("/{id}")
    public ImportJobDetailsResponse get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return importService.getJob(user, id);
    }

    @GetMapping("/{id}/errors")
    public ResponseEntity<byte[]> downloadErrors(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return CsvResponse.of("import-" + id + "-errors.csv", importService.getErrorsCsv(user, id));
    }
}
