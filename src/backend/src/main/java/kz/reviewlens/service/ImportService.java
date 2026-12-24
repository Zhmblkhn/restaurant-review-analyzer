package kz.reviewlens.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import kz.reviewlens.dto.ImportJobDetailsResponse;
import kz.reviewlens.dto.ImportJobResponse;
import kz.reviewlens.exception.NotFoundException;
import kz.reviewlens.importer.ImportQueue;
import kz.reviewlens.importer.ReviewCsvReader;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.ImportJob;
import kz.reviewlens.repository.ImportJobRepository;
import kz.reviewlens.repository.UserRepository;
import kz.reviewlens.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
public class ImportService {

    private static final int MAX_FILE_NAME_LENGTH = 255;

    private final AccessService access;
    private final ReviewCsvReader reader;
    private final ImportQueue queue;
    private final ImportJobRepository jobs;
    private final UserRepository users;

    public ImportService(AccessService access, ReviewCsvReader reader, ImportQueue queue, ImportJobRepository jobs,
                         UserRepository users) {
        this.access = access;
        this.reader = reader;
        this.queue = queue;
        this.jobs = jobs;
        this.users = users;
    }

    @Transactional
    public ImportJobResponse createJob(CurrentUser user, Long branchId, MultipartFile file) {
        Branch branch = access.getBranchForImport(user, branchId);
        byte[] content = getContent(file);
        // a wrong header is reported right away, not after the job has started
        reader.read(content);
        ImportJob job = jobs.saveAndFlush(
                new ImportJob(branch, users.getReferenceById(user.id()), getFileName(file)));
        queue.addFile(job.getId(), content);
        return ImportJobResponse.from(job);
    }

    public List<ImportJobResponse> getJobs(CurrentUser user, Long branchId) {
        access.getBranchForImport(user, branchId);
        return jobs.findTop50ByBranchIdOrderByIdDesc(branchId).stream().map(ImportJobResponse::from).toList();
    }

    public ImportJobDetailsResponse getJob(CurrentUser user, Long jobId) {
        return ImportJobDetailsResponse.from(findJob(user, jobId));
    }

    public byte[] getErrorsCsv(CurrentUser user, Long jobId) {
        List<List<Object>> rows = findJob(user, jobId).getErrors().stream()
                .map(error -> List.<Object>of(error.getRowNumber(), error.getReason()))
                .toList();
        return CsvWriter.write(List.of("row_number", "reason"), rows);
    }

    private ImportJob findJob(CurrentUser user, Long jobId) {
        ImportJob job = jobs.findById(jobId).orElseThrow(() -> new NotFoundException("Import job not found"));
        access.getBranchForImport(user, job.getBranch().getId());
        return job;
    }

    private byte[] getContent(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String getFileName(MultipartFile file) {
        String name = StringUtils.getFilename(StringUtils.cleanPath(String.valueOf(file.getOriginalFilename())));
        if (!StringUtils.hasText(name)) {
            return "reviews.csv";
        }
        return name.substring(0, Math.min(name.length(), MAX_FILE_NAME_LENGTH));
    }
}
