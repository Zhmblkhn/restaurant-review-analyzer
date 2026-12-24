package kz.reviewlens.dto;

import java.math.BigDecimal;

public record MapBranchResponse(
        Long id,
        String name,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        int reviewCount,
        BigDecimal averageRating,
        BigDecimal negativeShare) {
}
