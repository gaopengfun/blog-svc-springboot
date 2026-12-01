package com.genesis.blog.webapp.controller;

import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.dtos.FileUploadResult;
import com.genesis.blog.webapp.utils.SftpUtil;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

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
    private static final String PIC_WEBP = "image/webp";

    private static final String EXT_JPG = ".jpg";
    private static final String EXT_PNG = ".png";
    private static final String EXT_GIF = ".gif";
    private static final String EXT_WEBP = ".webp";

    /** 编辑器默认 accept=image/*，WebP 是浏览器截图/粘贴最常见的格式之一 */
    private static final String SUPPORTED_FORMATS = "仅支持jpg、png、webp、gif图片格式";

    private static final int UPLOAD_MAX_SIZE = 10 * 1024 * 1024;
    private static final int MAGIC_BYTES_LEN = 8;

    private final TokenAuthenticator tokenAuthenticator;
    private final SftpUtil sftpUtil;

    public UploadController(TokenAuthenticator tokenAuthenticator, SftpUtil sftpUtil) {
        this.tokenAuthenticator = tokenAuthenticator;
        this.sftpUtil = sftpUtil;
    }

    /**
     * 图片上传
     *
     * @param token    X-Token 鉴权头
     * @param file     文件
     * @throws IllegalStateException 异常
     */
    @RequestMapping("/image")
    public FileUploadResult uploadImg(@RequestHeader(value = TokenAuthenticator.HEADER, required = false) String token,
                                      @RequestParam("file") MultipartFile file) throws IllegalStateException {
        tokenAuthenticator.check(token);

        Assert.notNull(file, "file must be not null");

        String uploadContentType = file.getContentType();
        if (StringUtils.isBlank(uploadContentType)) {
            return new FileUploadResult("1001", "图片file不合法");
        }

        String expandedName = pickExtension(uploadContentType);
        if (StringUtils.isEmpty(expandedName)) {
            return new FileUploadResult("1002", SUPPORTED_FORMATS);
        }
        if (file.getSize() > UPLOAD_MAX_SIZE) {
            return new FileUploadResult("1003", "图片大小不得超过10M");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (Exception e) {
            logger.error("read upload bytes failed", e);
            return new FileUploadResult("1001", "图片file不合法");
        }
        String detectedExt = detectImageExtension(content);
        if (detectedExt == null || !detectedExt.equals(expandedName)) {
            return new FileUploadResult("1002", SUPPORTED_FORMATS);
        }

        String fileName = buildFileName(new Date(), expandedName);
        String url = null;
        try {
            url = sftpUtil.upload(new ByteArrayInputStream(content), fileName);
        } catch (Exception e) {
            logger.error("FtpUtil upload failed", e);
        }
        if (StringUtils.isEmpty(url)) {
            return new FileUploadResult("1004", "图片上传失败");
        }

        return new FileUploadResult("200", "操作成功", url);
    }

    static String buildFileName(Date now, String extension) {
        DateFormat df = new SimpleDateFormat(IMG_NAME_WITHOUT_LINE);
        // 毫秒时间戳在并发上传时可能撞车，追加随机串避免同名覆盖
        return df.format(now) + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8) + extension;
    }

    private static String pickExtension(String contentType) {
        switch (contentType) {
            case PIC_JPG:
            case PIC_P_JPG:
                return EXT_JPG;
            case PIC_PNG:
            case PIC_X_PNG:
                return EXT_PNG;
            case PIC_GIF:
                return EXT_GIF;
            case PIC_WEBP:
                return EXT_WEBP;
            default:
                return "";
        }
    }

    /**
     * 通过 magic bytes 识别真实图片类型，防止仅靠 Content-Type 伪造。
     */
    private static String detectImageExtension(byte[] bytes) {
        if (bytes == null || bytes.length < MAGIC_BYTES_LEN) {
            return null;
        }
        // JPEG: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return EXT_JPG;
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && (bytes[6] & 0xFF) == 0x1A && bytes[7] == 0x0A) {
            return EXT_PNG;
        }
        // GIF: 47 49 46 38 (GIF87a / GIF89a)
        if (bytes[0] == 0x47 && bytes[1] == 0x49 && bytes[2] == 0x46 && bytes[3] == 0x38
                && (bytes[4] == 0x37 || bytes[4] == 0x39) && bytes[5] == 0x61) {
            return EXT_GIF;
        }
        // WEBP: RIFF....WEBP（第 4-7 字节是长度，跳过）
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return EXT_WEBP;
        }
        return null;
    }

}
