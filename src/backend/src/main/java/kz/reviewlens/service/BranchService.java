package kz.reviewlens.service;

import java.util.List;
import kz.reviewlens.dto.BranchRequest;
import kz.reviewlens.dto.BranchResponse;
import kz.reviewlens.dto.MapBranchResponse;
import kz.reviewlens.exception.ConflictException;
import kz.reviewlens.exception.InvalidRequestException;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.Organization;
import kz.reviewlens.repository.BranchMapRepository;
import kz.reviewlens.repository.BranchRepository;
import kz.reviewlens.repository.OrganizationRepository;
import kz.reviewlens.security.CurrentUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BranchService {

    private final AccessService access;
    private final BranchRepository branches;
    private final BranchMapRepository branchMap;
    private final OrganizationRepository organizations;

    public BranchService(AccessService access, BranchRepository branches, BranchMapRepository branchMap,
                         OrganizationRepository organizations) {
        this.access = access;
        this.branches = branches;
        this.branchMap = branchMap;
        this.organizations = organizations;
    }

    public List<BranchResponse> getBranches(CurrentUser user) {
        return access.getVisibleBranches(user).stream().map(BranchResponse::from).toList();
    }

    public BranchResponse getBranch(CurrentUser user, Long id) {
        return BranchResponse.from(access.getVisibleBranch(user, id));
    }

    public List<MapBranchResponse> getMap(CurrentUser user) {
        return branchMap.findPins(access.getVisibleBranches(user).stream().map(Branch::getId).toList());
    }

    @Transactional
    public BranchResponse create(CurrentUser user, BranchRequest request) {
        Organization organization = organizations.getReferenceById(user.organizationId());
        Branch branch = new Branch(organization, request.externalCode(), request.name(), request.address());
        return save(branch, request);
    }

    @Transactional
    public BranchResponse update(CurrentUser user, Long id, BranchRequest request) {
        Branch branch = access.getVisibleBranch(user, id);
        branch.setExternalCode(request.externalCode());
        branch.setName(request.name());
        branch.setAddress(request.address());
        return save(branch, request);
    }

    private BranchResponse save(Branch branch, BranchRequest request) {
        if ((request.latitude() == null) != (request.longitude() == null)) {
            throw new InvalidRequestException("latitude and longitude must be set together");
        }
        branch.setLatitude(request.latitude());
        branch.setLongitude(request.longitude());
        if (request.status() != null) {
            branch.setStatus(request.status());
        }
        try {
            return BranchResponse.from(branches.saveAndFlush(branch));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("A branch with this external_code already exists");
        }
    }
}
