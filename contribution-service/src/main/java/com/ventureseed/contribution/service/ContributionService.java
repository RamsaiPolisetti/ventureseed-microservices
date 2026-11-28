package com.ventureseed.contribution.service;

import com.ventureseed.contribution.client.CampaignClient;
import com.ventureseed.contribution.entity.Contribution;
import com.ventureseed.contribution.repository.ContributionRepository;
import com.ventureseed.contribution.dto.ContributionRequest;

import feign.FeignException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ContributionService {

    private final ContributionRepository contributionRepository;
    private final CampaignClient campaignClient;
    private final String internalServiceKey;

    public ContributionService(
            ContributionRepository contributionRepository,
            CampaignClient campaignClient,
            @Value("${internal.service.key}") String internalServiceKey) {

        this.contributionRepository = contributionRepository;
        this.campaignClient = campaignClient;
        this.internalServiceKey = internalServiceKey;
    }

    @Transactional
    public Contribution createContribution(ContributionRequest request, Long backerId) {

        Contribution contribution = new Contribution();
        contribution.setCampaignId(request.campaignId());
        contribution.setBackerId(backerId);
        contribution.setAmount(request.amount());

        contribution.setStatus("SUCCESS");
        contribution.setCreatedAt(LocalDateTime.now());

        Contribution saved =
                contributionRepository.save(contribution);

        try {
            campaignClient.updateContribution(
                    contribution.getCampaignId(),
                    contribution.getAmount(),
                    internalServiceKey
            );
        } catch (FeignException exception) {
            if (exception.status() == HttpStatus.CONFLICT.value()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Campaign is already fully funded and cannot accept further contributions"
                );
            }
            throw exception;
        }

        return saved;
    }

    public List<Contribution> getAllContributions() {
        return contributionRepository.findAll();
    }

    public Contribution getContributionById(Long id, Long callerId, boolean admin) {

        Contribution contribution = contributionRepository.findById(id)
                .orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contribution not found")
                );
        if (!admin && !contribution.getBackerId().equals(callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can view only your own contributions");
        }
        return contribution;
    }

    public List<Contribution> getContributionsByCampaign(
            Long campaignId) {

        return contributionRepository
                .findByCampaignId(campaignId);
    }

    public List<Contribution> getContributionsByBacker(
            Long backerId) {

        return contributionRepository
                .findByBackerId(backerId);
    }
}
