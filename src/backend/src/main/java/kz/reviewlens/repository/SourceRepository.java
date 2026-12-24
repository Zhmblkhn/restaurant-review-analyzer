package kz.reviewlens.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import kz.reviewlens.model.Platform;
import kz.reviewlens.model.Source;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SourceRepository extends JpaRepository<Source, Long> {

    Optional<Source> findByBranchIdAndPlatform(Long branchId, Platform platform);

    List<Source> findByBranchIdIn(Collection<Long> branchIds);
}
