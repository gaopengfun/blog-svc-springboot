package com.genesis.blog.webapp.auth;

import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.exception.UnauthorizedException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

@Component
public class TokenAuthenticator {

    public static final String HEADER = "X-Token";

    private final TranslateConfig translateConfig;

    public TokenAuthenticator(TranslateConfig translateConfig) {
        this.translateConfig = translateConfig;
    }

    public void check(String token) {
        if (StringUtils.isBlank(token) || !StringUtils.equals(token, translateConfig.getToken())) {
            throw new UnauthorizedException();
        }
    }
}
