package com.ventureseed.contribution.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;

import java.math.BigDecimal;

@FeignClient(name = "campaign-service")
public interface CampaignClient {

    @PutMapping("/api/campaigns/{id}/contribution")
    Object updateContribution(
            @PathVariable("id") Long campaignId,
            @RequestParam("amount") BigDecimal amount,
            @RequestHeader("X-Internal-Service-Key") String serviceKey
    );
}
