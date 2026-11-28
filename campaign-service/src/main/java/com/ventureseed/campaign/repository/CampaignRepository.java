package com.ventureseed.campaign.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ventureseed.campaign.entity.Campaign;

public interface CampaignRepository
        extends JpaRepository<Campaign, Long> {

    List<Campaign> findByCreatorId(Long creatorId);

    List<Campaign> findByStatusIgnoreCase(String status);
}
