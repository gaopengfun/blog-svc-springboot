package com.genesis.blog.webapp.controller;

import com.genesis.blog.webapp.dtos.FileUploadResult;
import com.genesis.blog.webapp.utils.SftpUtil;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 图片上传
 *
 * @author penggao4
 */
@RestController
@RequestMapping("/upload")
public class UploadController {

    private static final Logger logger = LoggerFactory.getLogger(UploadController.class);

    private static final String IMG_NAME = "yyyyMMdd-HHmmss-SSS";
    private static final String IMG_NAME_WITHOUT_LINE = "yyyyMMddHHmmssSSS";

    private static final String PIC_JPG = "image/jpeg";
    private static final String PIC_P_JPG = "image/pjpeg";
    private static final String PIC_PNG = "image/png";
    private static final String PIC_X_PNG = "image/x-png";
    private static final String PIC_GIF = "image/gif";

    private static final int UPLOAD_MAX_SIZE = 10 * 1024 * 1024;

    /**
     * 图片上传
     *
     * @param file     文件
     * @param response 响应
     * @throws IllegalStateException 异常
     */
    @RequestMapping("/image")
    public FileUploadResult uploadImg(@RequestParam("file") MultipartFile file, HttpServletResponse response) throws IllegalStateException {

        Assert.notNull(file, "file must be not null");

        response.setContentType("text/html;charset=UTF-8");

        String uploadContentType = file.getContentType();
        if (StringUtils.isBlank(uploadContentType)) {
            return new FileUploadResult("1001", "图片file不合法");
        }

        String expandedName = "";
        switch (uploadContentType) {
            case PIC_JPG:
            case PIC_P_JPG:
                expandedName = ".jpg";
                break;
            case PIC_PNG:
            case PIC_X_PNG:
                expandedName = ".png";
                break;
            case PIC_GIF:
                expandedName = ".gif";
                break;
            default:
                break;
        }
        if (StringUtils.isEmpty(expandedName)) {
            return new FileUploadResult("1002", "仅支持jpg、png、gif图片格式");
        }
        if (file.getSize() > UPLOAD_MAX_SIZE) {
            return new FileUploadResult("1003", "图片大小不得超过10M");
        }

        DateFormat df = new SimpleDateFormat(IMG_NAME_WITHOUT_LINE);
        String fileName = df.format(new Date()) + expandedName;
        String url = null;
        try {
            url = SftpUtil.upload(file.getInputStream(), fileName);
        } catch (Exception e) {
            logger.error("FtpUtil upload failed", e);
        }
        if (StringUtils.isEmpty(url)) {
            return new FileUploadResult("1004", "图片上传失败");
        }

        return new FileUploadResult("200", "操作成功", url);
    }

}
