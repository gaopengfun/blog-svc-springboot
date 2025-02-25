package com.genesis.blog.webapp.filter;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * @author rlcai
 */
public class TokenFilter implements Filter {

    private static final Logger LOGGER = LoggerFactory.getLogger(TokenFilter.class);

    public static final int TIME_OUT = 3600 * 24;

    public static final String TOKEN = "token";

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        //从请求header中获取token
        String token = req.getHeader(TOKEN);
        if (StringUtils.isBlank(token)) {
            //从请求参数中获取token
            token = req.getParameter(TOKEN);
        }

        LOGGER.info("token: {}", token);

        chain.doFilter(request, response);
    }

    /**
     * 当前请求是否为ajax异步请求。
     *
     * @param request 当前request
     * @return 如果当前请求为ajax请求，返回true，否则返回false
     */
    private boolean isAjaxRequest(HttpServletRequest request) {
        return "XMLHttpRequest".equalsIgnoreCase(request
                .getHeader("x-requested-with"));
    }

    private boolean filterURI(HttpServletRequest request) {
        return !(request.getRequestURI().contains("/login/") ||
                request.getRequestURI().contains("ssoservice.jsp"));
    }


    @Override
    public void destroy() {

    }

}
