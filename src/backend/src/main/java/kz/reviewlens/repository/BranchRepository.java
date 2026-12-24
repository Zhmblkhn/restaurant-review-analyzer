package kz.reviewlens.repository;

import java.util.List;
import kz.reviewlens.model.Branch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    List<Branch> findByOrganizationIdOrderByName(Long organizationId);

    @Query("select b from User u join u.branches a join a.branch b where u.id = :userId order by b.name")
    List<Branch> findAssignedTo(Long userId);

    @Query("""
            select count(a) > 0 from User u join u.branches a
            where u.id = :userId and a.branch.id = :branchId and a.canImport = true
            """)
    boolean canImport(Long userId, Long branchId);
}
