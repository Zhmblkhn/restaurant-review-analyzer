package kz.reviewlens.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kz.reviewlens.model.Platform;

/** Id of the branch page on a review platform, for example the firm id on 2GIS. */
public record SourceLink(@NotNull Platform platform, @NotBlank @Size(max = 255) String externalId) {
}
