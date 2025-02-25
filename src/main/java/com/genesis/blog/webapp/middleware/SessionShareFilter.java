package com.genesis.blog.webapp.middleware;

import javax.servlet.*;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;

public class SessionShareFilter implements Filter {

    private String sessionId = "sid";
    private String cookieDomain = "";
    private String cookiePath = "/";

    public SessionShareFilter() {
    }

    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;
        Cookie[] cookies = request.getCookies();
        Cookie sCookie = null;
        String sid = "";
        if (cookies != null && cookies.length > 0) {
            for (int i = 0; i < cookies.length; ++i) {
                sCookie = cookies[i];
                if (sCookie.getName().equals(this.sessionId)) {
                    sid = sCookie.getValue();
                }
            }
        }

        if (sid == null || sid.length() == 0) {
            sid = UUID.randomUUID().toString();
            Cookie mycookies = new Cookie(this.sessionId, sid);
            mycookies.setMaxAge(-1);
            if (this.cookieDomain != null && this.cookieDomain.length() > 0) {
                mycookies.setDomain(this.cookieDomain);
            }

            mycookies.setPath(this.cookiePath);
            response.addCookie(mycookies);
        }

        filterChain.doFilter(new HttpServletRequestWrapper(sid, request), servletResponse);
    }

    public void init(FilterConfig filterConfig) throws ServletException {
        this.sessionId = filterConfig.getInitParameter("sessionId");
        if (this.sessionId == null) {
            this.sessionId = "sid";
        }

        this.cookieDomain = filterConfig.getInitParameter("cookieDomain");
        if (this.cookieDomain == null) {
            this.cookieDomain = "";
        }

        this.cookiePath = filterConfig.getInitParameter("cookiePath");
        if (this.cookiePath == null || this.cookiePath.length() == 0) {
            this.cookiePath = "/";
        }

    }

    public void destroy() {
    }

}
