package com.ventureseed.contribution.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ContributionRequest(@NotNull @Positive Long campaignId,
                                  @NotNull @Positive BigDecimal amount) {
}
