package com.genesis.blog.webapp.config;

import com.genesis.blog.webapp.filter.CrossDomainFilter;
import com.genesis.blog.webapp.filter.TokenFilter;
import com.genesis.blog.webapp.filter.XSSFilter;
import com.genesis.blog.webapp.middleware.SessionShareFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * 过滤器
 *
 * @author zzwang
 */
@Configuration
public class FilterConfig {

    /**
     * 过滤地址统配符
     */
    private static final String[] URL_PARAMETNER = {"/*"};

    /**
     * Session共享
     */
//    @Bean
//    public FilterRegistrationBean<SessionShareFilter> sessionShareFilter() {
//        FilterRegistrationBean<SessionShareFilter> registrationBean = new FilterRegistrationBean<SessionShareFilter>();
//        registrationBean.setFilter(new SessionShareFilter());
//        registrationBean.addUrlPatterns(URL_PARAMETNER);
//        registrationBean.addInitParameter("sessionId", "fun-id");
//        registrationBean.setName("sessionShare");
//        registrationBean.setOrder(Ordered.HIGHEST_PRECEDENCE);
//        return registrationBean;
//    }

    /**
     * 跨域
     */
    @Bean
    public FilterRegistrationBean<CrossDomainFilter> crossDomainFilter() {
        FilterRegistrationBean<CrossDomainFilter> registrationBean = new FilterRegistrationBean<>();
        registrationBean.setFilter(new CrossDomainFilter());
        registrationBean.addUrlPatterns(URL_PARAMETNER);
        registrationBean.setName("CrossDomainFilter");
        registrationBean.setOrder(1);
        return registrationBean;
    }

    /**
     * Token
     */
//    @Bean
//    public FilterRegistrationBean<TokenFilter> tokenFilter() {
//        FilterRegistrationBean<TokenFilter> registrationBean = new FilterRegistrationBean<>();
//        registrationBean.setFilter(new TokenFilter());
//        registrationBean.addUrlPatterns(URL_PARAMETNER);
//        registrationBean.setName("TokenFilter");
//        registrationBean.setOrder(2);
//        return registrationBean;
//    }

    /**
     * TraceIdFilter
     */
//    @Bean
//    public FilterRegistrationBean<TraceIdFilter> tomcatAccessLogFilter() {
//        FilterRegistrationBean<TraceIdFilter> registrationBean = new FilterRegistrationBean<TraceIdFilter>();
//        registrationBean.setFilter(new TraceIdFilter());
//        registrationBean.addUrlPatterns(URL_PARAMETNER);
//        registrationBean.setName("tomcatAccessLogFilter");
//        registrationBean.setOrder(3);
//        return registrationBean;
//    }

    /**
     * XSS Filter
     */
//    @Bean
//    public FilterRegistrationBean<XSSFilter> xssFilter() {
//        FilterRegistrationBean<XSSFilter> registrationBean = new FilterRegistrationBean<>();
//        registrationBean.setFilter(new XSSFilter());
//        registrationBean.addUrlPatterns(URL_PARAMETNER);
//        registrationBean.setName("XSSFilter");
//        registrationBean.setOrder(6);
//        return registrationBean;
//    }

}