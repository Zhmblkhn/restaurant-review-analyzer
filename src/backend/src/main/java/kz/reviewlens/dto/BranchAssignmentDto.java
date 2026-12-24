package kz.reviewlens.dto;

import jakarta.validation.constraints.NotNull;

public record BranchAssignmentDto(@NotNull Long branchId, boolean canImport) {
}
