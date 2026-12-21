package kz.reviewlens.repository;

import java.util.List;
import kz.reviewlens.model.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    List<Branch> findByOrganizationIdOrderByName(Long organizationId);
}
