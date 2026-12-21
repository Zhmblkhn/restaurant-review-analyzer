package kz.reviewlens.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import kz.reviewlens.model.BranchStatus;

public record BranchRequest(
        @NotBlank @Size(max = 64) String externalCode,
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 500) String address,
        @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
        BranchStatus status) {
}
