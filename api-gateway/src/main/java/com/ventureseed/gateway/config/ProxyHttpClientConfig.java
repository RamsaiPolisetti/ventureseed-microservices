package com.ventureseed.gateway.config;

import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.springframework.boot.http.client.HttpComponentsClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.autoconfigure.ClientHttpRequestFactoryBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ProxyHttpClientConfig {
    @Bean
    ClientHttpRequestFactoryBuilderCustomizer<HttpComponentsClientHttpRequestFactoryBuilder> forwardEncodedResponses() {
        // The proxy forwards Content-Encoding and the matching bytes to the requesting client.
        return builder -> builder.withHttpClientCustomizer(HttpClientBuilder::disableContentCompression);
    }
}
