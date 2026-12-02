package com.genesis.blog.webapp.utils;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Properties;

/**
 * @author penggao4
 */
@Component
public class SftpUtil {

    private static final Logger logger = LoggerFactory.getLogger(SftpUtil.class);

    private static final int PORT = 22;
    private static final int CONNECT_TIMEOUT_MS = 10000;

    private static final String IMAGE_PATH = "/root/webviews/static/sftp/images";
    private static final String PREFIX = "https://www.gaopeng.fun/static/sftp/images/";
    /** 生产主机公钥；缺失时 fail closed，绝不退回信任任意主机 */
    private static final String KNOWN_HOSTS_RESOURCE = "/ssh/known_hosts";

    private final String host;
    private final String username;
    private final String password;

    public SftpUtil(@Value("${sftp.host}") String host,
                    @Value("${sftp.username}") String username,
                    @Value("${sftp.password}") String password) {
        this.host = host;
        this.username = username;
        this.password = password;
    }

    /**
     * 上传文件
     *
     * @param file     文件
     * @param fileName 名称
     * @return 路径
     */
    public String upload(InputStream file, String fileName) {
        Session session = null;
        Channel channel = null;
        ChannelSftp sftp = null;
        try {
            JSch jsch = new JSch();
            pinHostKey(jsch);
            session = jsch.getSession(username, host, PORT);
            session.setPassword(password);
            logger.debug("sftp.host: {}", host);
            session.setConfig(sessionConfig());
            session.setTimeout(CONNECT_TIMEOUT_MS);
            // 连接/建通道都要有显式超时，否则网络黑洞会一直占着 Tomcat 线程
            session.connect(CONNECT_TIMEOUT_MS);

            channel = session.openChannel("sftp");
            channel.connect(CONNECT_TIMEOUT_MS);

            sftp = (ChannelSftp) channel;
            sftp.cd(IMAGE_PATH);
            sftp.put(file, fileName);

            return PREFIX + fileName;
        } catch (Exception e) {
            logger.error("upload image failed, fileName = {}", fileName, e);
            return null;
        } finally {
            closeQuietly(sftp, channel, session);
        }
    }

    /**
     * 固定生产主机的公钥。资源缺失或格式非法时直接抛错（fail closed），
     * 不再退回“信任任意主机”，避免密码认证被中间人截获。
     */
    static void pinHostKey(JSch jsch) throws JSchException {
        try (InputStream knownHosts = SftpUtil.class.getResourceAsStream(KNOWN_HOSTS_RESOURCE)) {
            if (knownHosts == null) {
                throw new JSchException("known_hosts resource missing: " + KNOWN_HOSTS_RESOURCE);
            }
            jsch.setKnownHosts(knownHosts);
        } catch (java.io.IOException e) {
            throw new JSchException("failed to read known_hosts: " + KNOWN_HOSTS_RESOURCE, e);
        }
    }

    static Properties sessionConfig() {
        Properties config = new Properties();
        config.put("StrictHostKeyChecking", "yes");
        config.put("PreferredAuthentications", "password");
        return config;
    }

    private static void closeQuietly(ChannelSftp sftp, Channel channel, Session session) {
        try {
            if (sftp != null) {
                sftp.disconnect();
            }
            if (channel != null) {
                channel.disconnect();
            }
            if (session != null) {
                session.disconnect();
            }
        } catch (Exception e) {
            logger.error("sftp closed failed", e);
        }
    }

}
