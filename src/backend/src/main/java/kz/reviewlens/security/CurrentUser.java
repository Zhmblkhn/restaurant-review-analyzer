package kz.reviewlens.security;

import kz.reviewlens.model.Role;

/** The signed-in user. Controllers get it with {@code @AuthenticationPrincipal}. */
public record CurrentUser(Long id, Long organizationId, Role role) {
}
