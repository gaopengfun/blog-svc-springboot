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

    private String token;

    private List<String> allowedOrigins = new ArrayList<String>();

    private Tencent tencent = new Tencent();

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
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
        List<String> missing = new ArrayList<String>();
        if (StringUtils.isBlank(token)) {
            missing.add("translate.token");
        }
        if (allowedOrigins == null || allowedOrigins.isEmpty()) {
            missing.add("translate.allowed-origins");
        }
        if (tencent == null) {
            missing.add("translate.tencent");
        } else {
            if (StringUtils.isBlank(tencent.getSecretId())) {
                missing.add("translate.tencent.secret-id");
            }
            if (StringUtils.isBlank(tencent.getSecretKey())) {
                missing.add("translate.tencent.secret-key");
            }
            if (StringUtils.isBlank(tencent.getRegion())) {
                missing.add("translate.tencent.region");
            }
        }
        if (!missing.isEmpty()) {
            String message = "translate config missing required properties: " + StringUtils.join(missing, ", ");
            logger.error(message);
            throw new IllegalStateException(message);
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
