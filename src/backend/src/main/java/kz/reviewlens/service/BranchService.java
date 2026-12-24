package kz.reviewlens.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import kz.reviewlens.dto.BranchRequest;
import kz.reviewlens.dto.BranchResponse;
import kz.reviewlens.dto.MapBranchResponse;
import kz.reviewlens.dto.SourceLink;
import kz.reviewlens.exception.ConflictException;
import kz.reviewlens.exception.InvalidRequestException;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.BranchStatus;
import kz.reviewlens.model.Organization;
import kz.reviewlens.model.Source;
import kz.reviewlens.repository.BranchMapRepository;
import kz.reviewlens.repository.BranchRepository;
import kz.reviewlens.repository.OrganizationRepository;
import kz.reviewlens.repository.SourceRepository;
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
    private final SourceRepository sources;

    public BranchService(AccessService access, BranchRepository branches, BranchMapRepository branchMap,
                         OrganizationRepository organizations, SourceRepository sources) {
        this.access = access;
        this.branches = branches;
        this.branchMap = branchMap;
        this.organizations = organizations;
        this.sources = sources;
    }

    public List<BranchResponse> getBranches(CurrentUser user) {
        return toResponses(access.getVisibleBranches(user));
    }

    public BranchResponse getBranch(CurrentUser user, Long id) {
        return toResponses(List.of(access.getVisibleBranch(user, id))).getFirst();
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

    /** A branch is never removed from the database, its reviews are still needed for the history. */
    @Transactional
    public void archive(CurrentUser user, Long id) {
        access.getVisibleBranch(user, id).setStatus(BranchStatus.ARCHIVED);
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
            branch = branches.saveAndFlush(branch);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("A branch with this external_code already exists");
        }
        if (request.sources() != null) {
            saveSources(branch, request.sources());
        }
        return toResponses(List.of(branch)).getFirst();
    }

    /** Sources are kept even without an id, because imported reviews point to them. */
    private void saveSources(Branch branch, List<SourceLink> links) {
        long platforms = links.stream().map(SourceLink::platform).distinct().count();
        if (platforms != links.size()) {
            throw new InvalidRequestException("A platform is listed more than once");
        }
        sources.findByBranchIdIn(List.of(branch.getId())).forEach(source -> source.setExternalLocationId(null));
        for (SourceLink link : links) {
            Source source = sources.findByBranchIdAndPlatform(branch.getId(), link.platform())
                    .orElseGet(() -> sources.save(new Source(branch, link.platform())));
            source.setExternalLocationId(link.externalId().strip());
        }
        sources.flush();
    }

    private List<BranchResponse> toResponses(List<Branch> list) {
        Map<Long, List<SourceLink>> links = sources.findByBranchIdIn(list.stream().map(Branch::getId).toList())
                .stream()
                .filter(source -> source.getExternalLocationId() != null)
                .sorted(Comparator.comparing(source -> source.getPlatform().getCode()))
                .collect(Collectors.groupingBy(
                        source -> source.getBranch().getId(),
                        Collectors.mapping(
                                source -> new SourceLink(source.getPlatform(), source.getExternalLocationId()),
                                Collectors.toList())));
        return list.stream()
                .map(branch -> BranchResponse.from(branch, links.getOrDefault(branch.getId(), List.of())))
                .toList();
    }
}
