package kz.reviewlens.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import kz.reviewlens.importer.ImportResult;
import kz.reviewlens.importer.ReviewImporter;
import kz.reviewlens.model.Branch;
import kz.reviewlens.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImportService {

    private final AccessService access;
    private final ReviewImporter importer;

    public ImportService(AccessService access, ReviewImporter importer) {
        this.access = access;
        this.importer = importer;
    }

    public ImportResult importFile(CurrentUser user, Long branchId, MultipartFile file) {
        Branch branch = access.getBranchForImport(user, branchId);
        try {
            return importer.importFile(branch, file.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
