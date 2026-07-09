package com.genesis.blog.webapp.utils;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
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
            session = jsch.getSession(username, host, PORT);
            session.setPassword(password);
            logger.warn("sftp.host: {}", host);
            Properties configTemp = new Properties();
            configTemp.put("StrictHostKeyChecking", "no");
            configTemp.put("PreferredAuthentications", "password");
            session.setConfig(configTemp);
            session.setTimeout(CONNECT_TIMEOUT_MS);
            session.connect();

            channel = session.openChannel("sftp");
            channel.connect();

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
