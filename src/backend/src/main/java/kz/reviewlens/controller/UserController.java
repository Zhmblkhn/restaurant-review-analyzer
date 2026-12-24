package kz.reviewlens.controller;

import jakarta.validation.Valid;
import java.util.List;
import kz.reviewlens.dto.BranchAssignmentDto;
import kz.reviewlens.dto.CreateUserRequest;
import kz.reviewlens.dto.UpdateUserRequest;
import kz.reviewlens.dto.UserResponse;
import kz.reviewlens.security.CurrentUser;
import kz.reviewlens.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/users")
@PreAuthorize("hasAnyRole('OWNER', 'ADMINISTRATOR')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserResponse> list(@AuthenticationPrincipal CurrentUser user) {
        return userService.getUsers(user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(
            @AuthenticationPrincipal CurrentUser user, @Valid @RequestBody CreateUserRequest request) {
        return userService.create(user, request);
    }

    @PatchMapping("/{id}")
    public UserResponse update(
            @AuthenticationPrincipal CurrentUser user,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request) {
        return userService.update(user, id, request);
    }

    @PutMapping("/{id}/branches")
    public UserResponse assignBranches(
            @AuthenticationPrincipal CurrentUser user,
            @PathVariable Long id,
            @RequestBody List<@Valid BranchAssignmentDto> assignments) {
        return userService.assignBranches(user, id, assignments);
    }
}
