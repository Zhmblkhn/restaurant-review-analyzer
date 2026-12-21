package kz.reviewlens.repository;

import java.util.List;
import kz.reviewlens.model.ImportJob;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportJobRepository extends JpaRepository<ImportJob, Long> {

    List<ImportJob> findTop50ByBranchIdOrderByIdDesc(Long branchId);
}
