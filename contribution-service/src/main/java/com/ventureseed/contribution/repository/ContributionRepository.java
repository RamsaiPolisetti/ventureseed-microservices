package com.ventureseed.contribution.repository;

import com.ventureseed.contribution.entity.Contribution;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContributionRepository
        extends JpaRepository<Contribution, Long> {

    List<Contribution> findByCampaignId(Long campaignId);

    List<Contribution> findByBackerId(Long backerId);
}