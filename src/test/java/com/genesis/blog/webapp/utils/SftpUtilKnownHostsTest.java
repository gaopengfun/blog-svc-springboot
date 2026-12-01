package com.genesis.blog.webapp.utils;

import com.jcraft.jsch.HostKey;
import com.jcraft.jsch.JSch;
import org.junit.Test;

import java.util.Properties;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class SftpUtilKnownHostsTest {

    @Test
    public void shouldPinProductionHostKey() throws Exception {
        JSch jsch = new JSch();

        SftpUtil.pinHostKey(jsch);

        HostKey[] keys = jsch.getHostKeyRepository().getHostKey("106.14.116.13", null);
        assertNotNull("JSch 没有读到 known_hosts", keys);
        assertTrue("known_hosts 未固定生产主机密钥", keys.length > 0);
    }

    @Test
    public void shouldRequireStrictHostKeyChecking() {
        Properties config = SftpUtil.sessionConfig();

        assertEquals("yes", config.getProperty("StrictHostKeyChecking"));
        assertEquals("password", config.getProperty("PreferredAuthentications"));
    }
}