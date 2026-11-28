
package com.ventureseed.campaign.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ventureseed.campaign.dto.CampaignRequest;
import com.ventureseed.campaign.entity.Campaign;
import com.ventureseed.campaign.repository.CampaignRepository;

@Service
public class CampaignService {

    private final CampaignRepository campaignRepository;
    private final String internalServiceKey;

    public CampaignService(CampaignRepository campaignRepository,
                           @Value("${internal.service.key}") String internalServiceKey) {
        this.campaignRepository = campaignRepository;
        this.internalServiceKey = internalServiceKey;
    }

    public Campaign createCampaign(CampaignRequest request, Long creatorId) {
        Campaign campaign = new Campaign();
        campaign.setCreatorId(creatorId);
        applyEditableFields(campaign, request);
        campaign.setCurrentAmount(BigDecimal.ZERO);
        campaign.setStatus("ACTIVE");
        return campaignRepository.save(campaign);
    }

    public List<Campaign> getAllCampaigns() {
        return campaignRepository.findAll();
    }

    /**
     * Returns every campaign when no status is supplied, or only campaigns in the
     * requested lifecycle state. The allowed states are validated at the API edge.
     */
    public List<Campaign> getCampaigns(String status) {
        if (status == null || status.isBlank()) {
            return getAllCampaigns();
        }
        return campaignRepository.findByStatusIgnoreCase(status);
    }

    public Campaign getCampaignById(Long id) {

        return campaignRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Campaign not found with ID: " + id
                        )
                );
    }

    public Campaign updateCampaign(Long id, CampaignRequest updatedCampaign, Long callerId, boolean admin) {

        Campaign existing = getCampaignById(id);
        requireOwnerOrAdmin(existing, callerId, admin);
        applyEditableFields(existing, updatedCampaign);
        return campaignRepository.save(existing);
    }

    public void deleteCampaign(Long id, Long callerId, boolean admin) {

        Campaign campaign = getCampaignById(id);
        requireOwnerOrAdmin(campaign, callerId, admin);
        campaignRepository.delete(campaign);
    }

    @Transactional
    public Campaign updateContribution(Long id, BigDecimal amount, String suppliedServiceKey) {

        if (!internalServiceKey.equals(suppliedServiceKey)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Contribution updates are internal only");
        }

        Campaign campaign = getCampaignById(id);

        // A completed campaign is immutable from a funding perspective. This
        // protects the campaign target from being exceeded by later requests.
        if ("FUNDED".equalsIgnoreCase(campaign.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Campaign is already fully funded and cannot accept further contributions"
            );
        }

        BigDecimal current = campaign.getCurrentAmount() == null
                ? BigDecimal.ZERO
                : campaign.getCurrentAmount();

        campaign.setCurrentAmount(current.add(amount));

        if (campaign.getTargetAmount() != null &&
                campaign.getCurrentAmount()
                        .compareTo(campaign.getTargetAmount()) >= 0) {

            campaign.setStatus("FUNDED");
        }

        return campaignRepository.save(campaign);
    }

    public List<Campaign> getCampaignsByCreator(Long creatorId) {
        return campaignRepository.findByCreatorId(creatorId);
    }

    private void applyEditableFields(Campaign campaign, CampaignRequest request) {
        campaign.setTitle(request.title().trim());
        campaign.setDescription(request.description().trim());
        campaign.setTargetAmount(request.targetAmount());
        campaign.setDeadline(request.deadline());
    }

    private void requireOwnerOrAdmin(Campaign campaign, Long callerId, boolean admin) {
        if (!admin && !campaign.getCreatorId().equals(callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can modify only your own campaigns");
        }
    }
}
