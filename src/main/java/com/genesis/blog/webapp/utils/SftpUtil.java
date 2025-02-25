package com.genesis.blog.webapp.utils;

import com.jcraft.jsch.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.Properties;

/**
 * @author penggao4
 */
public class SftpUtil {

    private static final Logger logger = LoggerFactory.getLogger(SftpUtil.class);

    private static Session session;
    private static Channel channel;
    private static ChannelSftp sftp;

    private static final String HOST = "106.14.116.13";
    private static final String USER_NAME = "root";
    private static final String PASSWORD = "gl^p@s#2v0f9y!0";
    private static final int PORT = 22;

    private static final String IMAGE_PATH = "/root/webviews/static/sftp/images";
    private static final String PREFIX = "https://www.gaopeng.fun/static/sftp/images/";

    /**
     * 上传文件
     *
     * @param file 文件
     * @param fileName 名称
     * @return 路径
     */
    public static String upload(InputStream file, String fileName) {
        try {
            JSch jsch = new JSch();
            session = jsch.getSession(USER_NAME, HOST, PORT);
            session.setPassword(PASSWORD);
            Properties configTemp = new Properties();
            configTemp.put("StrictHostKeyChecking", "no");
            configTemp.put("PreferredAuthentications", "password");
            session.setConfig(configTemp);
            session.setTimeout(10000);
            session.connect();

            channel = session.openChannel("sftp");
            channel.connect();

            sftp = (ChannelSftp) channel;
            sftp.cd(IMAGE_PATH);
            sftp.put(file, fileName);

            return PREFIX + fileName;
        } catch (Exception e) {
            logger.error("upload image failed, fileName = {}", fileName, e);
        } finally {
            closeChannel();
        }
        return null;
    }

    /**
     * 断开SFTP Channel、Session连接
     */
    private static void closeChannel() {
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

    /**
     * 创建一个文件目录
     */
    private void createDir(String createPath) {
        try {
            if (isDirExist(createPath)) {
                sftp.cd(createPath);
                return;
            }
            String[] pathArray = createPath.split("/");
            StringBuilder filePath = new StringBuilder("/");
            for (String path : pathArray) {
                if ("".equals(path)) {
                    continue;
                }
                filePath.append(path).append("/");
                if (!isDirExist(filePath.toString())) {
                    // 建立目录
                    sftp.mkdir(filePath.toString());
                    // 进入并设置为当前目录
                }
                sftp.cd(filePath.toString());
            }
            sftp.cd(createPath);
        } catch (SftpException e) {
            e.printStackTrace();
        }
    }

    /**
     * 判断目录是否存在
     */
    private boolean isDirExist(String directory) {
        try {
            SftpATTRS sftpAttrs = sftp.lstat(directory);
            return sftpAttrs.isDir();
        } catch (Exception e) {
            logger.error("isDirExist error", e);
        }
        return false;
    }

}
