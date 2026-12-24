package kz.reviewlens.dto;

import java.math.BigDecimal;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.BranchStatus;

public record BranchResponse(
        Long id,
        String externalCode,
        String name,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        BranchStatus status) {

    public static BranchResponse from(Branch branch) {
        return new BranchResponse(branch.getId(), branch.getExternalCode(), branch.getName(), branch.getAddress(),
                branch.getLatitude(), branch.getLongitude(), branch.getStatus());
    }
}
