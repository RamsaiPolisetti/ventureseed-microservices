package com.ventureseed.contribution.service;

import com.ventureseed.contribution.client.CampaignClient;
import com.ventureseed.contribution.dto.ContributionRequest;
import com.ventureseed.contribution.entity.Contribution;
import com.ventureseed.contribution.repository.ContributionRepository;
import feign.FeignException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ContributionServiceTests {
    private final ContributionRepository repository = mock(ContributionRepository.class);
    private final CampaignClient campaignClient = mock(CampaignClient.class);
    private final ContributionService service = new ContributionService(repository, campaignClient, "internal-key");

    @Test
    void contributionUsesTheAuthenticatedBackerAndUpdatesTheCampaign() {
        when(repository.save(any(Contribution.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Contribution result = service.createContribution(new ContributionRequest(9L, new BigDecimal("25.00")), 3L);

        assertThat(result.getBackerId()).isEqualTo(3L);
        assertThat(result.getStatus()).isEqualTo("SUCCESS");
        verify(campaignClient).updateContribution(9L, new BigDecimal("25.00"), "internal-key");
    }

    @Test
    void fundedCampaignConflictIsReturnedToTheClient() {
        when(repository.save(any(Contribution.class))).thenAnswer(invocation -> invocation.getArgument(0));
        FeignException conflict = mock(FeignException.class);
        when(conflict.status()).thenReturn(409);
        doThrow(conflict).when(campaignClient).updateContribution(anyLong(), any(BigDecimal.class), anyString());

        org.springframework.web.server.ResponseStatusException exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        org.springframework.web.server.ResponseStatusException.class,
                        () -> service.createContribution(
                                new ContributionRequest(9L, new BigDecimal("25.00")), 3L));

        assertThat(exception.getStatusCode().value()).isEqualTo(409);
        assertThat(exception.getReason()).contains("already fully funded");
    }
}
