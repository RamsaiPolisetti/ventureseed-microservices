package com.ventureseed.gateway.config;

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
    public RouterFunction<ServerResponse> authServiceRoute() {
        return GatewayRouterFunctions.route("auth-service")
                .route(GatewayRequestPredicates.path("/api/auth/**"), HandlerFunctions.http())
                .filter(LoadBalancerFilterFunctions.lb("auth-service"))
                .build();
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

