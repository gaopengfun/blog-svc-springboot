package com.genesis.blog.webapp.filter;

import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.exception.UnauthorizedException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 写接口的前置鉴权过滤器。
 *
 * <p>必须比 DispatcherServlet 的参数解析更早执行：上传接口的 multipart、翻译接口的 JSON
 * 都会在进入 controller 方法前被完整解析，若把鉴权留在方法体里，未授权请求也能消耗
 * 临时磁盘/堆/线程。该过滤器通过 FilterRegistrationBean 只挂到写接口路径上。
 */
public class AuthFilter implements Filter {

    private static final String UNAUTHORIZED_BODY =
            "{\"success\":false,\"message\":\"unauthorized\",\"data\":null}";

    private final TokenAuthenticator tokenAuthenticator;

    public AuthFilter(TokenAuthenticator tokenAuthenticator) {
        this.tokenAuthenticator = tokenAuthenticator;
    }

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        // 预检请求交给 CrossDomainFilter 处理；这里放行，避免 CORS 变更后把预检挡成 401
        if ("OPTIONS".equalsIgnoreCase(httpRequest.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        try {
            tokenAuthenticator.check(httpRequest.getHeader(TokenAuthenticator.HEADER));
        } catch (UnauthorizedException e) {
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            httpResponse.setCharacterEncoding("UTF-8");
            httpResponse.setContentType("application/json;charset=UTF-8");
            httpResponse.getWriter().write(UNAUTHORIZED_BODY);
            return;
        }
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
    }
}