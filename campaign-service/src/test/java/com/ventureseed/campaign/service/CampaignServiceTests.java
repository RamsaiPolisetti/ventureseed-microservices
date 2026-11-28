package com.ventureseed.campaign.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.ventureseed.campaign.dto.CampaignRequest;
import com.ventureseed.campaign.entity.Campaign;
import com.ventureseed.campaign.repository.CampaignRepository;

class CampaignServiceTests {
    private final CampaignRepository repository = mock(CampaignRepository.class);
    private final CampaignService service = new CampaignService(repository, "internal-key");

    @Test
    void createSetsTheAuthenticatedCreatorAndDefaults() {
        CampaignRequest request = new CampaignRequest("Solar Farm", "Community solar project", new BigDecimal("1000.00"), LocalDate.now().plusDays(10));
        when(repository.save(any(Campaign.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Campaign campaign = service.createCampaign(request, 7L);

        assertThat(campaign.getCreatorId()).isEqualTo(7L);
        assertThat(campaign.getCurrentAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(campaign.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void updateRejectsANonOwner() {
        Campaign campaign = new Campaign();
        campaign.setCreatorId(7L);
        when(repository.findById(1L)).thenReturn(Optional.of(campaign));

        assertThatThrownBy(() -> service.updateCampaign(1L,
                new CampaignRequest("Title", "Description", BigDecimal.TEN, LocalDate.now().plusDays(1)), 8L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("only your own");
    }

    @Test
    void getCampaignsUsesTheStatusQueryWhenAStatusIsSupplied() {
        Campaign activeCampaign = new Campaign();
        activeCampaign.setStatus("ACTIVE");
        when(repository.findByStatusIgnoreCase("ACTIVE")).thenReturn(List.of(activeCampaign));

        List<Campaign> campaigns = service.getCampaigns("ACTIVE");

        assertThat(campaigns).containsExactly(activeCampaign);
        verify(repository).findByStatusIgnoreCase("ACTIVE");
        verify(repository, never()).findAll();
    }

    @Test
    void updateContributionRejectsAnAlreadyFundedCampaign() {
        Campaign campaign = new Campaign();
        campaign.setStatus("FUNDED");
        campaign.setCurrentAmount(new BigDecimal("1000.00"));
        campaign.setTargetAmount(new BigDecimal("1000.00"));
        when(repository.findById(1L)).thenReturn(Optional.of(campaign));

        assertThatThrownBy(() -> service.updateContribution(1L, BigDecimal.TEN, "internal-key"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> assertThat(((ResponseStatusException) exception).getStatusCode())
                        .isEqualTo(org.springframework.http.HttpStatus.CONFLICT))
                .hasMessageContaining("already fully funded");

        verify(repository, never()).save(any(Campaign.class));
    }
}
