package com.genesis.blog.webapp.exception;

import com.genesis.blog.model.Article;
import org.junit.Test;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    @Test
    public void shouldReturnBadRequestWhenRequestParamTypeMismatches() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        // id=abc 会让 Spring 抛 MethodArgumentTypeMismatchException，属于客户端错误
        mockMvc.perform(get("/typed").param("id", "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void shouldReturnBadRequestWhenModelAttributeBindingFails() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        // reviews=abc 无法绑定到 Integer，Spring 抛 BindException
        mockMvc.perform(get("/bound").param("reviews", "abc"))
                .andExpect(status().isBadRequest());
    }

    /** 测试夹具：直接抛出 multipart 超限异常，验证 advice 的映射 */
    @RestController
    static class ThrowingController {

        @RequestMapping("/boom")
        public String boom() {
            throw new MaxUploadSizeExceededException(1024L);
        }

        @RequestMapping("/typed")
        public String typed(@RequestParam("id") Long id) {
            return "ok";
        }

        @RequestMapping("/bound")
        public String bound(@ModelAttribute Article article) {
            return "ok";
        }
    }
}