package kz.reviewlens.dto;

import jakarta.validation.constraints.Size;
import kz.reviewlens.model.Role;

/** Only the fields that are sent are changed. */
public record UpdateUserRequest(@Size(min = 1, max = 255) String fullName, Role role, Boolean enabled) {
}
