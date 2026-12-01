package com.genesis.blog.webapp.exception;

import org.junit.Test;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class GlobalExceptionHandlerTest {

    @Test
    public void shouldReturnPayloadTooLargeWhenUploadExceedsLimit() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(get("/boom"))
                .andExpect(status().isPayloadTooLarge());
    }

    /** 测试夹具：直接抛出 multipart 超限异常，验证 advice 的映射 */
    @RestController
    static class ThrowingController {

        @RequestMapping("/boom")
        public String boom() {
            throw new MaxUploadSizeExceededException(1024L);
        }
    }
}