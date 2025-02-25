package com.genesis.blog.webapp.config;

import org.apache.catalina.LifecycleListener;
import org.apache.catalina.core.AprLifecycleListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * tomcat配置
 *
 * @author zzwang
 */
@Configuration
public class TomcatConfig {
    /**
     * tomcat protocol配置
     */
    @Value("${server.tomcat.protocol:}")
    private String tomcatProtocol;

    @Bean
    public TomcatServletWebServerFactory servletContainer() {
        TomcatServletWebServerFactory tomcat = new TomcatServletWebServerFactory();
        if (!StringUtils.isEmpty(tomcatProtocol)) {
            LifecycleListener arpLifecycle = new AprLifecycleListener();
            tomcat.setProtocol(tomcatProtocol);
            tomcat.addContextLifecycleListeners(arpLifecycle);
        }
        return tomcat;
    }
}
