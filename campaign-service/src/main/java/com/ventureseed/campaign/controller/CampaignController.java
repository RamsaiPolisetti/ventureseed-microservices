
package com.ventureseed.campaign.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ventureseed.campaign.dto.CampaignRequest;
import com.ventureseed.campaign.entity.Campaign;
import com.ventureseed.campaign.service.CampaignService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

@RestController
@RequestMapping("/api/campaigns")
@Validated
public class CampaignController {

    private final CampaignService campaignService;
    private final String instanceId;

    public CampaignController(
            CampaignService campaignService,
            @Value("${eureka.instance.instance-id}") String instanceId) {
        this.campaignService = campaignService;
        this.instanceId = instanceId;
    }

    @PostMapping
    public ResponseEntity<Campaign> createCampaign(
            @Valid @RequestBody CampaignRequest request,
            Authentication authentication) {
        return ResponseEntity.status(201).body(campaignService.createCampaign(request, currentUserId(authentication)));
    }

    @GetMapping
    public ResponseEntity<List<Campaign>> getAllCampaigns(
            @RequestParam(required = false)
            @Pattern(regexp = "ACTIVE|FUNDED", message = "Status must be ACTIVE or FUNDED")
            String status) {
        return ResponseEntity.ok(campaignService.getCampaigns(status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Campaign> getCampaign(@PathVariable Long id) {
        return ResponseEntity.ok(campaignService.getCampaignById(id));
    }

    /**
     * Diagnostic endpoint used to demonstrate that Gateway requests are sent to
     * different Eureka-registered campaign-service instances.
     */
    @GetMapping("/instance")
    public ResponseEntity<Map<String, String>> instance() {
        return ResponseEntity.ok(Map.of("instanceId", instanceId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Campaign> updateCampaign(
            @PathVariable Long id,
            @Valid @RequestBody CampaignRequest campaign,
            Authentication authentication) {
        return ResponseEntity.ok(campaignService.updateCampaign(id, campaign, currentUserId(authentication), isAdmin(authentication)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCampaign(@PathVariable Long id, Authentication authentication) {
        campaignService.deleteCampaign(id, currentUserId(authentication), isAdmin(authentication));
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/contribution")
    public ResponseEntity<Campaign> updateContribution(
            @PathVariable Long id,
            @RequestParam @jakarta.validation.constraints.Positive BigDecimal amount,
            @RequestHeader("X-Internal-Service-Key") String serviceKey) {
        return ResponseEntity.ok(
                campaignService.updateContribution(id, amount, serviceKey)
        );
    }

    @GetMapping("/creator/{creatorId}")
    public ResponseEntity<List<Campaign>> getCampaignsByCreator(
            @PathVariable Long creatorId) {
        return ResponseEntity.ok(
                campaignService.getCampaignsByCreator(creatorId)
        );
    }

    private Long currentUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getDetails() instanceof Long userId)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Valid user identity is required");
        }
        return userId;
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}
