package kz.reviewlens.controller;

import kz.reviewlens.importer.ImportResult;
import kz.reviewlens.security.CurrentUser;
import kz.reviewlens.service.ImportService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    public ImportResult upload(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam("branch_id") Long branchId,
            @RequestParam MultipartFile file) {
        return importService.importFile(user, branchId, file);
    }
}
