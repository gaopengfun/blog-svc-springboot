package com.genesis.blog.webapp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ImportResource;

/**
 * @author penggao4
 */
@SpringBootApplication
@ImportResource(value = {"classpath:config/applicationContext_datasource.xml", "classpath:config/applicationContext_dao.xml"})
@ComponentScan({"com.genesis.blog"})
public class RunApplication {

    /**
     * logger
     */
    private static final Logger logger = LoggerFactory.getLogger(RunApplication.class);

    /**
     * 程序入口方法
     *
     * @param args args
     */
    public static void main(String[] args) {
        if (args.length == 0 || !"start".equals(args[0])) {
            logger.error("missing startup argument: expected 'start' as the first argument");
            // 缺少参数时静默退出 0 会让启动脚本/容器误以为进程启动成功
            System.exit(1);
            return;
        }
        try {
            logger.warn("starting...");
            SpringApplication.run(RunApplication.class, args);
            logger.warn("start successfully");
        } catch (Throwable e) {
            logger.error(e.getMessage(), e);
            // 启动失败必须以非 0 退出，否则启动脚本/容器会把一个已死的进程当成启动成功
            System.exit(1);
        }
    }

}