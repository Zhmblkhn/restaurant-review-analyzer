package kz.reviewlens.dto;

import java.util.List;
import kz.reviewlens.model.Organization;
import kz.reviewlens.model.Role;
import kz.reviewlens.model.User;

public record UserResponse(
        Long id,
        String email,
        String fullName,
        Role role,
        boolean enabled,
        OrganizationResponse organization,
        List<BranchAssignmentDto> branches) {

    public record OrganizationResponse(Long id, String name) {
    }

    public static UserResponse from(User user) {
        Organization organization = user.getOrganization();
        List<BranchAssignmentDto> branches = user.getBranches().stream()
                .map(assignment -> new BranchAssignmentDto(assignment.getBranch().getId(), assignment.isCanImport()))
                .toList();
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole(),
                user.isEnabled(), new OrganizationResponse(organization.getId(), organization.getName()), branches);
    }
}
