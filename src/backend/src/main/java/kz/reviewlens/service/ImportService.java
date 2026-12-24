package kz.reviewlens.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import kz.reviewlens.dto.AnalysisProgress;
import kz.reviewlens.dto.ImportJobDetailsResponse;
import kz.reviewlens.dto.ImportJobResponse;
import kz.reviewlens.exception.NotFoundException;
import kz.reviewlens.importer.ImportQueue;
import kz.reviewlens.importer.ReviewCsvReader;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.ImportJob;
import kz.reviewlens.model.ImportStatus;
import kz.reviewlens.repository.ImportJobRepository;
import kz.reviewlens.repository.ImportProgressRepository;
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
    private final ImportProgressRepository progress;

    public ImportService(AccessService access, ReviewCsvReader reader, ImportQueue queue, ImportJobRepository jobs,
                         UserRepository users, ImportProgressRepository progress) {
        this.access = access;
        this.reader = reader;
        this.queue = queue;
        this.jobs = jobs;
        this.users = users;
        this.progress = progress;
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
        return ImportJobResponse.from(job, null);
    }

    public List<ImportJobResponse> getJobs(CurrentUser user, Long branchId) {
        access.getBranchForImport(user, branchId);
        List<ImportJob> list = jobs.findTop50ByBranchIdOrderByIdDesc(branchId);
        Map<Long, AnalysisProgress> progress = this.progress.getProgress(list.stream().map(ImportJob::getId).toList());
        return list.stream().map(job -> ImportJobResponse.from(job, getProgress(job, progress))).toList();
    }

    public ImportJobDetailsResponse getJob(CurrentUser user, Long jobId) {
        ImportJob job = findJob(user, jobId);
        return ImportJobDetailsResponse.from(job, getProgress(job, progress.getProgress(List.of(job.getId()))));
    }

    /** A finished job without new reviews has nothing to analyze, its analysis is finished at once. */
    private AnalysisProgress getProgress(ImportJob job, Map<Long, AnalysisProgress> progress) {
        if (job.getStatus() == ImportStatus.QUEUED || job.getStatus() == ImportStatus.RUNNING
                || job.getStatus() == ImportStatus.FAILED) {
            return null;
        }
        return progress.getOrDefault(job.getId(), AnalysisProgress.EMPTY);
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
