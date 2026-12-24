package kz.reviewlens.controller;

import jakarta.validation.Valid;
import java.util.List;
import kz.reviewlens.dto.BranchRequest;
import kz.reviewlens.dto.BranchResponse;
import kz.reviewlens.dto.MapBranchResponse;
import kz.reviewlens.security.CurrentUser;
import kz.reviewlens.service.BranchService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/branches")
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    @GetMapping
    public List<BranchResponse> list(@AuthenticationPrincipal CurrentUser user) {
        return branchService.getBranches(user);
    }

    @GetMapping("/map")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    public List<MapBranchResponse> map(@AuthenticationPrincipal CurrentUser user) {
        return branchService.getMap(user);
    }

    @GetMapping("/{id}")
    public BranchResponse get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return branchService.getBranch(user, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'ADMINISTRATOR')")
    public BranchResponse create(
            @AuthenticationPrincipal CurrentUser user, @Valid @RequestBody BranchRequest request) {
        return branchService.create(user, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'ADMINISTRATOR')")
    public void archive(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        branchService.archive(user, id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMINISTRATOR')")
    public BranchResponse update(
            @AuthenticationPrincipal CurrentUser user,
            @PathVariable Long id,
            @Valid @RequestBody BranchRequest request) {
        return branchService.update(user, id, request);
    }
}
