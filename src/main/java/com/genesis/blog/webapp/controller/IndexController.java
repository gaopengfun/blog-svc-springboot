package com.genesis.blog.webapp.controller;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import java.net.InetAddress;

@Controller
public class IndexController {

    private static volatile String ipAddress;
    private static final Object LOCKER = new Object();
    private static volatile boolean lockerCheck = false;

    /**
     * index
     */
    @RequestMapping(value = "/", method = RequestMethod.GET)
    @ResponseBody
    public String index() {
        return "api-blog started successfully";
    }

    /**
     * 负载均衡测试页面
     *
     * @return
     */
    @RequestMapping(value = "/1.jsp", method = RequestMethod.GET)
    @ResponseBody
    public String check() {
        try {
            if (StringUtils.isBlank(ipAddress)) {
                if (!lockerCheck) {
                    synchronized (LOCKER) {
                        if (!lockerCheck) {
                            InetAddress addr = InetAddress.getLocalHost();
                            ipAddress = addr.getHostAddress();
                        }
                        lockerCheck = true;
                    }
                }
            }
            return ipAddress;
        } catch (Exception e) {
            return "error";
        }
    }

}
