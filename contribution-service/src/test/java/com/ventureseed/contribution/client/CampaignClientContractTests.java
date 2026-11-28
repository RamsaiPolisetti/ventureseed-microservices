package com.ventureseed.contribution.client;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Consumer contract test for the Contribution-to-Campaign service API.
 * It prevents accidental changes to the Feign service name, route, and
 * required request parameters used by the two microservices.
 */
class CampaignClientContractTests {

    @Test
    void contributionToCampaignHttpContractIsStable() throws NoSuchMethodException {
        FeignClient feignClient = CampaignClient.class.getAnnotation(FeignClient.class);
        Method method = CampaignClient.class.getMethod(
                "updateContribution", Long.class, java.math.BigDecimal.class, String.class);
        PutMapping mapping = method.getAnnotation(PutMapping.class);

        assertThat(feignClient.name()).isEqualTo("campaign-service");
        assertThat(mapping.value()).containsExactly("/api/campaigns/{id}/contribution");
        assertThat(method.getParameters()[0].getAnnotation(PathVariable.class).value()).isEqualTo("id");
        assertThat(method.getParameters()[1].getAnnotation(RequestParam.class).value()).isEqualTo("amount");
        assertThat(method.getParameters()[2].getAnnotation(RequestHeader.class).value())
                .isEqualTo("X-Internal-Service-Key");
    }
}
