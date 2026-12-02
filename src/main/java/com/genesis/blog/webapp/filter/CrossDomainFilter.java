package com.genesis.blog.webapp.filter;

import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 跨域拦截器
 *
 * <p>CORS 逻辑（含 Origin 白名单）在此统一处理；不再依赖外部配置类，避免与业务模块（如 TranslateConfig）耦合。
 *
 * @author penggao4
 */
public class CrossDomainFilter implements Filter {

    private static final List<String> ALLOWED_ORIGINS = Collections.unmodifiableList(
            Arrays.asList("https://gaopeng.fun", "https://www.gaopeng.fun"));

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletResponse httpServletResponse = (HttpServletResponse) response;
        HttpServletRequest httpServletRequest = (HttpServletRequest) request;

        // 基础安全响应头：纯 JSON API 也能受益，避免 MIME 嗅探/被嵌入第三方页面
        httpServletResponse.setHeader("X-Content-Type-Options", "nosniff");
        httpServletResponse.setHeader("X-Frame-Options", "DENY");
        httpServletResponse.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");

        String origin = httpServletRequest.getHeader("Origin");
        if (allowedToCROS(origin)) {
            httpServletResponse.setHeader("Access-Control-Allow-Origin", origin);
            httpServletResponse.setHeader("Vary", "Origin");
            httpServletResponse.setHeader("Access-Control-Max-Age", "1800");
            httpServletResponse.setHeader("Access-Control-Allow-Headers", "Content-Type, Content-Length, Authorization, Accept, X-Requested-With, X-Token");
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
     * 允许跨域逻辑
     *
     * @param origin origin
     * @return Boolean
     */
    private boolean allowedToCROS(String origin) {
        return StringUtils.isNotBlank(origin) && ALLOWED_ORIGINS.contains(origin);
    }
}
