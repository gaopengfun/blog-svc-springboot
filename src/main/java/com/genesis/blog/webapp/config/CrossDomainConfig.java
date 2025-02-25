package com.genesis.blog.webapp.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author rlcai
 */
@Configuration
public class CrossDomainConfig {

    /**
     * 跨域允许地址
     */
    @Value("${domain.allow-cross-domains}")
    private String allowCrossDomains;

    @Bean
    public String cloudDevOrigin() {
        return allowCrossDomains;
    }
}
