package com.genesis.blog.webapp.config;

import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.filter.AuthFilter;
import com.genesis.blog.webapp.filter.CrossDomainFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 过滤器
 *
 */
@Configuration
public class FilterConfig {

    public FilterConfig() {
    }

    /**
     * 过滤地址统配符
     */
    private static final String[] URL_PARAMETNER = {"/*"};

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
     * 写接口前置鉴权：在 multipart/JSON 解析之前拒绝未授权请求。
     * 只挂写接口路径，公开的 get/getSimple/getById/review 不走这里。
     */
    @Bean
    public FilterRegistrationBean<AuthFilter> authFilter(TokenAuthenticator tokenAuthenticator) {
        FilterRegistrationBean<AuthFilter> registrationBean = new FilterRegistrationBean<>();
        registrationBean.setFilter(new AuthFilter(tokenAuthenticator));
        registrationBean.addUrlPatterns(
                "/upload/*",
                "/article/add",
                "/article/edit",
                "/article/del",
                "/translate/*");
        registrationBean.setName("AuthFilter");
        registrationBean.setOrder(2);
        return registrationBean;
    }

}