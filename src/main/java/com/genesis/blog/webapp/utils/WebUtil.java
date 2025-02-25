package com.genesis.blog.webapp.utils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Web层的工具类。
 *
 * @author znyin
 */
public class WebUtil {
    /**
     * log
     */
    private static Logger log = LoggerFactory.getLogger(WebUtil.class);

    /**
     * sessionkey
     */
    private static final String SESSION_KEY = "SESSION_KEY_CURRENT_USER";

    /**
     * 设置请求缓存时间
     *
     * @param response response
     * @param time     time
     */
    public static void setCacheTime(HttpServletResponse response, int time) {
        if (time > 0) {
            response.setHeader("Cache-Control", "max-age=" + time);
            response.setDateHeader("Expires", System.currentTimeMillis() + time * 1000);
        }
    }

    /**
     * 获取JSON并且设置请求缓存时间
     *
     * @param response response
     * @param callback callback
     * @param obj      obj
     * @param time     time
     * @return JSON
     */
    public static String getJSONSetCacheTime(HttpServletResponse response, String callback, Object obj, int time) {
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/html; charset=utf-8");
        setCacheTime(response, time);
        String jsonStr;
        if (StringUtils.isEmpty(callback)) {
            jsonStr = JSON.toJSONString(obj, SerializerFeature.BrowserCompatible, SerializerFeature.DisableCircularReferenceDetect);
        } else {
            jsonStr = callback + "(" + JSON.toJSONString(obj, SerializerFeature.BrowserCompatible, SerializerFeature.DisableCircularReferenceDetect) + ");";
        }
        return jsonStr;
    }

    public static Object getJSONSetCacheTimeObj(HttpServletResponse response, String callback, Object obj, int time) {
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/html; charset=utf-8");
        setCacheTime(response, time);
        Object jsonObj;
        if (StringUtils.isEmpty(callback)) {
            jsonObj = obj;
        } else {
            jsonObj = callback + "(" + obj + ");";
        }
        return jsonObj;
    }

    /**
     * 从HttpServletRequest取得客户端真实IP。
     *
     * @param request HttpServletRequest
     * @return ip地址
     */
    public static String getIP(HttpServletRequest request) {
        String ipAddress = null;
        String unknown = "unknown";
        ipAddress = request.getHeader("x-forwarded-for");
        if (ipAddress == null || ipAddress.length() == 0 || unknown.equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("Proxy-Client-IP");
        }
        if (ipAddress == null || ipAddress.length() == 0 || unknown.equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ipAddress == null || ipAddress.length() == 0 || unknown.equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getRemoteAddr();
            if (ipAddress.equals("127.0.0.1")) {
                // 根据网卡取本机配置的IP
                InetAddress inet = null;
                try {
                    inet = InetAddress.getLocalHost();
                } catch (UnknownHostException e) {
                    e.printStackTrace();
                }
                ipAddress = inet.getHostAddress();
            }

        }

        // 对于通过多个代理的情况，第一个IP为客户端真实IP,多个IP按照','分割
        if (ipAddress != null && ipAddress.length() > 15) {
            if (ipAddress.indexOf(",") > -1) {
                ipAddress = ipAddress.substring(0, ipAddress.indexOf(","));
            }
        }
        return ipAddress;
    }


    /**
     * 判断是否为移动端
     *
     * @param request request
     * @return boolean
     */
    public static boolean isMobile(HttpServletRequest request) {
        try {
            String phoneReg = "\\b(ip(hone|od)|android|opera m(ob|in)i"
                    + "|windows (phone|ce)|blackberry"
                    + "|s(ymbian|eries60|amsung)|p(laybook|alm|rofile/midp"
                    + "|laystation portable)|nokia|fennec|htc[-_]"
                    + "|up.browser|[1-4][0-9]{2}x[1-4][0-9]{2})\\b";
            //String tableReg = "\\b(tablet|(Nexus 7)|up.browser" + "|[1-4][0-9]{2}x[1-4][0-9]{2})\\b";

            // 移动设备正则匹配：手机端、平板
            Pattern phonePat = Pattern.compile(phoneReg, Pattern.CASE_INSENSITIVE);
            //Pattern tablePat = Pattern.compile(tableReg, Pattern.CASE_INSENSITIVE);

            String userAgent = request.getHeader("USER-AGENT").toLowerCase();
            if (null == userAgent) {
                userAgent = "";
            }
            // 匹配
            Matcher matcherPhone = phonePat.matcher(userAgent);
            //Matcher matcherTable = tablePat.matcher(userAgent);
            return matcherPhone.find();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 过滤xss攻击
     *
     * @param value value
     * @return
     */
    public static String cleanXSS(String value) {
        value = value.replaceAll("<", "& lt;").replaceAll(">", "& gt;");
        value = value.replaceAll("\\(", "& #40;").replaceAll("\\)", "& #41;");
        value = value.replaceAll("'", "& #39;");
        value = value.replaceAll("`", "& #96;");
        value = value.replaceAll("eval\\((.*)\\)", "");
        value = value.replaceAll("[\\\"\\\'][\\s]*javascript:(.*)[\\\"\\\']", "\"\"");
        value = value.replaceAll("script", "");
        return value;
    }

}
