package kz.reviewlens.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {
}
