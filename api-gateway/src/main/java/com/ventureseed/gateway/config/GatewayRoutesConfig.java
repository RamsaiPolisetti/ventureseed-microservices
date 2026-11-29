package com.ventureseed.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions;
import org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.cloud.gateway.server.mvc.predicate.GatewayRequestPredicates;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

@Configuration
public class GatewayRoutesConfig {

    @Bean
    public RouterFunction<ServerResponse> authServiceRoute(@Value("${AUTH_SERVICE_URL:}") String authServiceUrl) {
        var route = GatewayRouterFunctions.route("auth-service")
                .route(GatewayRequestPredicates.path("/api/auth/**"), HandlerFunctions.http());
        if (!authServiceUrl.isBlank()) {
            return route.before(BeforeFilterFunctions.uri(authServiceUrl.trim())).build();
        }
        return route.filter(LoadBalancerFilterFunctions.lb("auth-service")).build();
    }

    @Bean
    public RouterFunction<ServerResponse> campaignServiceRoute() {
        return GatewayRouterFunctions.route("campaign-service")
                .route(GatewayRequestPredicates.path("/api/campaigns/**"), HandlerFunctions.http())
                .filter(LoadBalancerFilterFunctions.lb("campaign-service"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> contributionServiceRoute() {
        return GatewayRouterFunctions.route("contribution-service")
                .route(GatewayRequestPredicates.path("/api/contributions/**"), HandlerFunctions.http())
                .filter(LoadBalancerFilterFunctions.lb("contribution-service"))
                .build();
    }
}

