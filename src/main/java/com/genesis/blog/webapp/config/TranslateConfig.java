package com.genesis.blog.webapp.config;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "translate")
public class TranslateConfig {

    private static final Logger logger = LoggerFactory.getLogger(TranslateConfig.class);

    private String internalToken;

    private List<String> allowedOrigins = new ArrayList<String>();

    private Tencent tencent = new Tencent();

    public String getInternalToken() {
        return internalToken;
    }

    public void setInternalToken(String internalToken) {
        this.internalToken = internalToken;
    }

    public List<String> getAllowedOrigins() {
        return allowedOrigins;
    }

    public void setAllowedOrigins(List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    public Tencent getTencent() {
        return tencent;
    }

    public void setTencent(Tencent tencent) {
        this.tencent = tencent;
    }

    @PostConstruct
    public void validate() {
        if (StringUtils.isBlank(internalToken)) {
            logger.warn("translate.internal-token is not configured, translation endpoints will reject all requests");
        }
        if (allowedOrigins == null || allowedOrigins.isEmpty()) {
            logger.warn("translate.allowed-origins is empty, CORS will reject all origins");
        }
        if (tencent == null) {
            logger.warn("translate.tencent is not configured, translation will fail");
            return;
        }
        if (StringUtils.isBlank(tencent.getSecretId()) || StringUtils.isBlank(tencent.getSecretKey())) {
            logger.warn("translate.tencent credentials incomplete, translation will fail");
        }
        if (StringUtils.isBlank(tencent.getRegion())) {
            logger.warn("translate.tencent.region is not configured, translation will fail");
        }
    }

    public static class Tencent {
        private String secretId;
        private String secretKey;
        private String region;
        private String endpoint;

        public String getSecretId() {
            return secretId;
        }

        public void setSecretId(String secretId) {
            this.secretId = secretId;
        }

        public String getSecretKey() {
            return secretKey;
        }

        public void setSecretKey(String secretKey) {
            this.secretKey = secretKey;
        }

        public String getRegion() {
            return region;
        }

        public void setRegion(String region) {
            this.region = region;
        }

        public String getEndpoint() {
            return endpoint;
        }

        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }
    }
}
