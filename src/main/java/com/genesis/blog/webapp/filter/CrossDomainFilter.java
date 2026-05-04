package com.genesis.blog.webapp.filter;

import com.genesis.blog.webapp.config.TranslateConfig;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 跨域拦截器
 *
 * @author penggao4
 */
public class CrossDomainFilter implements Filter {

    private final TranslateConfig translateConfig;

    public CrossDomainFilter(TranslateConfig translateConfig) {
        this.translateConfig = translateConfig;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletResponse httpServletResponse = (HttpServletResponse) response;
        HttpServletRequest httpServletRequest = (HttpServletRequest) request;

        String origin = httpServletRequest.getHeader("Origin");
        if (allowedToCROS(origin)) {
            httpServletResponse.setHeader("Access-Control-Allow-Origin", origin);
            httpServletResponse.setHeader("Vary", "Origin");
            httpServletResponse.setHeader("Access-Control-Max-Age", "1800");
            httpServletResponse.setHeader("Access-Control-Allow-Headers", "Content-Type, Content-Length, Authorization, Accept, X-Requested-With, Token, X-Internal-Token");
            httpServletResponse.setHeader("Access-Control-Allow-Methods", "POST, GET, OPTIONS");
            httpServletResponse.setHeader("Access-Control-Allow-Credentials", "true");
        }

        if (HttpMethod.OPTIONS.toString().equals(httpServletRequest.getMethod())) {
            httpServletResponse.setStatus(HttpStatus.OK.value());
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void destroy() {
    }

    /**
     * 是否允许添加 CROS
     *
     * @param origin Origin
     * @return Boolean
     */
    private Boolean allowedToCROS(String origin) {
        if (StringUtils.isBlank(origin)) {
            return Boolean.FALSE;
        }
        if (translateConfig == null) {
            return Boolean.FALSE;
        }
        List<String> allowOrigins = translateConfig.getAllowedOrigins();
        if (allowOrigins == null || allowOrigins.isEmpty()) {
            return Boolean.FALSE;
        }
        return allowOrigins.contains(origin);
    }

}
