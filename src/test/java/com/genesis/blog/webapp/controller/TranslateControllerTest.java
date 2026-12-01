package com.genesis.blog.webapp.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.dtos.TranslateBatchRequest;
import com.genesis.blog.webapp.dtos.TranslateItemResult;
import com.genesis.blog.webapp.exception.GlobalExceptionHandler;
import com.genesis.blog.webapp.filter.CrossDomainFilter;
import com.genesis.blog.webapp.service.TencentTranslateService;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Arrays;
import java.util.Collections;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(MockitoJUnitRunner.class)
public class TranslateControllerTest {

    private static final int MAX_BATCH_SIZE = 200;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void shouldReturnUnauthorizedWhenTokenMismatchAndNotCallService() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        TranslateBatchRequest request = new TranslateBatchRequest();
        request.setWords(Arrays.asList("hello", "dog", "apple", "purple", "computer"));

        mockMvc.perform(post("/translate/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "wrong-token")
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        Mockito.verifyNoInteractions(service);
    }

    @Test
    public void shouldReturnWordSuccessResponse() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        TranslateItemResult result = new TranslateItemResult();
        result.setWord("hello");
        result.setTranslatedText("你好");
        result.setSuccess(true);
        Mockito.when(service.translateWord("hello")).thenReturn(result);

        mockMvc.perform(post("/translate/word")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "expected-token")
                .content("{\"word\":\"hello\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.word").value("hello"))
                .andExpect(jsonPath("$.data.translatedText").value("你好"));
    }

    @Test
    public void shouldReturnBadRequestWhenWordRequestIsNull() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        mockMvc.perform(post("/translate/word")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "expected-token")
                .content("null"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        Mockito.verifyNoInteractions(service);
    }

    @Test
    public void shouldReturnBadRequestWhenWordIsBlank() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        mockMvc.perform(post("/translate/word")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "expected-token")
                .content("{\"word\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        Mockito.verifyNoInteractions(service);
    }

    @Test
    public void shouldReturnBadRequestWhenBatchIsEmpty() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        mockMvc.perform(post("/translate/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "expected-token")
                .content("{\"words\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        Mockito.verifyNoInteractions(service);
    }

    @Test
    public void shouldReturnBadRequestWhenBatchExceedsLimit() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        TranslateBatchRequest request = new TranslateBatchRequest();
        request.setWords(Collections.nCopies(MAX_BATCH_SIZE + 1, "hello"));

        mockMvc.perform(post("/translate/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "expected-token")
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        Mockito.verifyNoInteractions(service);
    }

    @Test
    public void shouldReturnBatchSuccessResponse() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        TranslateItemResult ok = new TranslateItemResult();
        ok.setWord("hello");
        ok.setTranslatedText("你好");
        ok.setSuccess(true);

        TranslateItemResult failed = new TranslateItemResult();
        failed.setWord("broken");
        failed.setSuccess(false);
        failed.setMessage("translate failed");

        Mockito.when(service.translateBatch(Arrays.asList("hello", "broken")))
                .thenReturn(Arrays.asList(ok, failed));

        TranslateBatchRequest request = new TranslateBatchRequest();
        request.setWords(Arrays.asList("hello", "broken"));

        mockMvc.perform(post("/translate/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "expected-token")
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].success").value(true))
                .andExpect(jsonPath("$.data[1].success").value(false));
    }

    @Test
    public void shouldReturnBadRequestWhenBatchContainsNullElement() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        mockMvc.perform(post("/translate/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "expected-token")
                .content("{\"words\":[\"hello\",null,\"world\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        Mockito.verifyNoInteractions(service);
    }

    @Test
    public void shouldReturnBadRequestWhenBatchContainsBlankElement() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        mockMvc.perform(post("/translate/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "expected-token")
                .content("{\"words\":[\"hello\",\"   \",\"world\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        Mockito.verifyNoInteractions(service);
    }

    @Test
    public void shouldReturnBadRequestWhenWordExceedsMaxLength() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        String longWord = String.join("", Collections.nCopies(201, "a"));

        mockMvc.perform(post("/translate/word")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "expected-token")
                .content("{\"word\":\"" + longWord + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        Mockito.verifyNoInteractions(service);
    }

    @Test
    public void shouldReplaceOverLengthBatchItemWithEmptyAndCallService() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        TranslateItemResult ok = new TranslateItemResult();
        ok.setWord("hello");
        ok.setTranslatedText("你好");
        ok.setSuccess(true);

        TranslateItemResult empty = new TranslateItemResult();
        empty.setWord("");
        empty.setTranslatedText("");
        empty.setSuccess(true);

        Mockito.when(service.translateBatch(Arrays.asList("hello", "")))
                .thenReturn(Arrays.asList(ok, empty));

        String longWord = String.join("", Collections.nCopies(201, "a"));
        TranslateBatchRequest request = new TranslateBatchRequest();
        request.setWords(Arrays.asList("hello", longWord));

        mockMvc.perform(post("/translate/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "expected-token")
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].word").value("hello"))
                .andExpect(jsonPath("$.data[1].word").value(""));

        Mockito.verify(service).translateBatch(Arrays.asList("hello", ""));
    }

    @Test
    public void shouldReturnBadRequestForMalformedJson() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        mockMvc.perform(post("/translate/word")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Token", "expected-token")
                .content("{invalid json"))
                .andExpect(status().isBadRequest());

        Mockito.verifyNoInteractions(service);
    }

    @Test
    public void shouldSetVaryOriginWhenOriginIsAllowed() throws Exception {
        CrossDomainFilter filter = new CrossDomainFilter();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("GET");
        request.addHeader("Origin", "https://gaopeng.fun");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        org.junit.Assert.assertEquals("https://gaopeng.fun", response.getHeader("Access-Control-Allow-Origin"));
        org.junit.Assert.assertEquals("Origin", response.getHeader("Vary"));
    }

    @Test
    public void shouldNotSetCorsHeadersForDisallowedOrigin() throws Exception {
        CrossDomainFilter filter = new CrossDomainFilter();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("OPTIONS");
        request.addHeader("Origin", "https://evil.com");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        org.junit.Assert.assertNull(response.getHeader("Access-Control-Allow-Origin"));
        org.junit.Assert.assertNull(response.getHeader("Vary"));
        org.junit.Assert.assertEquals(200, response.getStatus());
    }

    @Test
    public void shouldReturnMethodNotAllowedWhenUsingWrongHttpMethod() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        // /translate/word 只接受 POST；框架级的 405 不能被兜底改写成 500
        mockMvc.perform(get("/translate/word"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.success").value(false));

        Mockito.verifyNoInteractions(service);
    }

    @Test
    public void shouldReturnUnsupportedMediaTypeWhenBodyIsNotJson() throws Exception {
        TranslateConfig config = createConfig();
        TencentTranslateService service = Mockito.mock(TencentTranslateService.class);
        MockMvc mockMvc = createMockMvc(service, config);

        mockMvc.perform(post("/translate/batch")
                .contentType(MediaType.TEXT_PLAIN)
                .header("X-Token", "expected-token")
                .content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.success").value(false));

        Mockito.verifyNoInteractions(service);
    }

    private TranslateConfig createConfig() {
        TranslateConfig config = new TranslateConfig();
        config.setToken("expected-token");
        return config;
    }

    private MockMvc createMockMvc(TencentTranslateService service, TranslateConfig config) {
        TokenAuthenticator authenticator = new TokenAuthenticator(config);
        TranslateController controller = new TranslateController(service, authenticator);
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }
}
