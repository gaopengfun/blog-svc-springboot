package com.genesis.blog.webapp.controller;

import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.dtos.FileUploadResult;
import com.genesis.blog.webapp.exception.GlobalExceptionHandler;
import com.genesis.blog.webapp.utils.SftpUtil;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.InputStream;
import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(MockitoJUnitRunner.class)
public class UploadControllerTest {

    private static final String TOKEN = "expected-token";

    private UploadController controller;
    private SftpUtil sftpUtil;
    private MockMvc mockMvc;

    @Before
    public void setUp() {
        TranslateConfig config = new TranslateConfig();
        config.setToken(TOKEN);
        sftpUtil = Mockito.mock(SftpUtil.class);
        controller = new UploadController(new TokenAuthenticator(config), sftpUtil);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    public void shouldReturnBadRequestWhenFilePartIsMissing() throws Exception {
        // 缺 file 参数属于客户端错误，不能被兜底 Exception 处理器改写成 500
        mockMvc.perform(post("/upload/image").header("X-Token", TOKEN))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void shouldAcceptWebpImage() throws Exception {
        // 编辑器默认 accept=image/*，WebP 是用户最常撞上的格式；后端需要同步支持并校验 RIFF 魔数
        byte[] webp = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 1, 2, 3};
        MockMultipartFile file = new MockMultipartFile("file", "a.webp", "image/webp", webp);
        Mockito.when(sftpUtil.upload(Mockito.any(InputStream.class), Mockito.anyString()))
                .thenReturn("https://example.com/a.webp");

        FileUploadResult result = controller.uploadImg(TOKEN, file);

        assertEquals("https://example.com/a.webp", result.getUrl());
    }

    @Test
    public void shouldReturnJsonWhenUploadSucceeds() throws Exception {
        // 控制器手动设置的 text/html 会让 Jackson 无法按预设 Content-Type 写 JSON
        byte[] webp = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 1, 2, 3};
        Mockito.when(sftpUtil.upload(Mockito.any(InputStream.class), Mockito.anyString()))
                .thenReturn("https://example.com/a.webp");

        mockMvc.perform(multipart("/upload/image")
                .file(new MockMultipartFile("file", "a.webp", "image/webp", webp))
                .header("X-Token", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://example.com/a.webp"));
    }

    @Test
    public void shouldGenerateUniqueFileNamesWithinSameMillisecond() {
        Date now = new Date(0L);

        String first = UploadController.buildFileName(now, ".png");
        String second = UploadController.buildFileName(now, ".png");

        // 同一毫秒并发上传不能生成同名文件，否则后一张会覆盖前一张
        assertNotEquals(first, second);
        assertTrue(first.matches("\\d{17}-[0-9a-f]{8}\\.png"));
    }

    @Test
    public void shouldReturnUnauthorizedWhenTokenIsMissing() throws Exception {
        // 用带 file 的 multipart 请求让参数解析先通过，才能走到方法体里的鉴权
        mockMvc.perform(multipart("/upload/image")
                .file(new MockMultipartFile("file", "a.png", "image/png", new byte[]{1, 2, 3})))
                .andExpect(status().isUnauthorized());
    }
}