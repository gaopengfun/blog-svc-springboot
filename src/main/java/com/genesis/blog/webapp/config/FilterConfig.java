package com.genesis.blog.webapp.config;

import com.genesis.blog.webapp.filter.CrossDomainFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 过滤器
 *
 * @author zzwang
 */
@Configuration
public class FilterConfig {

    private final TranslateConfig translateConfig;

    public FilterConfig(TranslateConfig translateConfig) {
        this.translateConfig = translateConfig;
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
        registrationBean.setFilter(new CrossDomainFilter(translateConfig));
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