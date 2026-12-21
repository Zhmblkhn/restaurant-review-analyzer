package kz.reviewlens.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import kz.reviewlens.dto.BranchAssignmentDto;
import kz.reviewlens.dto.CreateUserRequest;
import kz.reviewlens.dto.UserResponse;
import kz.reviewlens.exception.ConflictException;
import kz.reviewlens.exception.InvalidRequestException;
import kz.reviewlens.exception.NotFoundException;
import kz.reviewlens.model.BranchAssignment;
import kz.reviewlens.model.Role;
import kz.reviewlens.model.User;
import kz.reviewlens.repository.OrganizationRepository;
import kz.reviewlens.repository.UserRepository;
import kz.reviewlens.security.CurrentUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository users;
    private final OrganizationRepository organizations;
    private final AccessService access;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, OrganizationRepository organizations, AccessService access,
                       PasswordEncoder passwordEncoder) {
        this.users = users;
        this.organizations = organizations;
        this.access = access;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserResponse> getUsers(CurrentUser currentUser) {
        return users.findByOrganizationIdOrderByEmail(currentUser.organizationId()).stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional
    public UserResponse create(CurrentUser currentUser, CreateUserRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new InvalidRequestException("password is too long");
        }
        User user = new User(
                organizations.getReferenceById(currentUser.organizationId()),
                request.email().toLowerCase(Locale.ROOT),
                passwordEncoder.encode(request.password()),
                request.fullName(),
                request.role());
        try {
            return UserResponse.from(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("A user with this email already exists");
        }
    }

    @Transactional
    public UserResponse assignBranches(CurrentUser currentUser, Long userId, List<BranchAssignmentDto> assignments) {
        User user = users.findById(userId)
                .filter(found -> found.getOrganization().getId().equals(currentUser.organizationId()))
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (user.getRole() != Role.BRANCH_MANAGER) {
            throw new InvalidRequestException("Branches can be assigned only to a branch manager");
        }
        long uniqueBranches = assignments.stream().map(BranchAssignmentDto::branchId).distinct().count();
        if (uniqueBranches != assignments.size()) {
            throw new InvalidRequestException("A branch is listed more than once");
        }
        List<BranchAssignment> newAssignments = assignments.stream()
                .map(item -> new BranchAssignment(
                        access.getVisibleBranch(currentUser, item.branchId()), item.canImport()))
                .toList();
        user.getBranches().clear();
        user.getBranches().addAll(newAssignments);
        return UserResponse.from(user);
    }
}
