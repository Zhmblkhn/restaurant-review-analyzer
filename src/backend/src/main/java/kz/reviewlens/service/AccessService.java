package kz.reviewlens.service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.Role;
import kz.reviewlens.repository.BranchRepository;
import kz.reviewlens.security.CurrentUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Decides which branches a user can work with. */
@Service
@Transactional(readOnly = true)
public class AccessService {

    private final BranchRepository branches;

    public AccessService(BranchRepository branches) {
        this.branches = branches;
    }

    public List<Branch> getVisibleBranches(CurrentUser user) {
        if (user.role() == Role.BRANCH_MANAGER) {
            return branches.findAssignedTo(user.id());
        }
        return branches.findByOrganizationIdOrderByName(user.organizationId());
    }

    /** A foreign branch looks the same as a missing one, so ids of other chains cannot be guessed. */
    public Branch getVisibleBranch(CurrentUser user, Long branchId) {
        return getVisibleBranches(user).stream()
                .filter(branch -> branch.getId().equals(branchId))
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException("No access to this branch"));
    }

    /** Returns the requested branches in the same order, or all visible ones if nothing is requested. */
    public List<Branch> getSelectedBranches(CurrentUser user, List<Long> branchIds) {
        List<Branch> visible = getVisibleBranches(user);
        if (branchIds == null || branchIds.isEmpty()) {
            return visible;
        }
        Map<Long, Branch> byId = visible.stream().collect(Collectors.toMap(Branch::getId, Function.identity()));
        if (!byId.keySet().containsAll(branchIds)) {
            throw new AccessDeniedException("No access to this branch");
        }
        return branchIds.stream().distinct().map(byId::get).toList();
    }

    public Branch getBranchForImport(CurrentUser user, Long branchId) {
        Branch branch = getVisibleBranch(user, branchId);
        if (user.role() == Role.BRANCH_MANAGER && !branches.canImport(user.id(), branchId)) {
            throw new AccessDeniedException("Import is not allowed for this branch");
        }
        return branch;
    }
}
