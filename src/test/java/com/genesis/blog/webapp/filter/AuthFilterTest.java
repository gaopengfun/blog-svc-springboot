package com.genesis.blog.webapp.filter;

import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.config.TranslateConfig;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

public class AuthFilterTest {

    private static final String TOKEN = "expected-token";

    private AuthFilter authFilter;

    @Before
    public void setUp() {
        TranslateConfig config = new TranslateConfig();
        config.setToken(TOKEN);
        authFilter = new AuthFilter(new TokenAuthenticator(config));
    }

    @Test
    public void shouldRejectRequestWithoutTokenBeforeInvokingChain() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/upload/image");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        authFilter.doFilter(request, response, chain);

        Assert.assertEquals(401, response.getStatus());
        Assert.assertNull("未鉴权的请求不能进入后续解析/控制器", chain.getRequest());
        Assert.assertTrue(response.getContentAsString().contains("\"success\":false"));
    }

    @Test
    public void shouldRejectRequestWithWrongToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/upload/image");
        request.addHeader(TokenAuthenticator.HEADER, "wrong");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        authFilter.doFilter(request, response, chain);

        Assert.assertEquals(401, response.getStatus());
        Assert.assertNull(chain.getRequest());
    }

    @Test
    public void shouldPassRequestWithValidToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/upload/image");
        request.addHeader(TokenAuthenticator.HEADER, TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        authFilter.doFilter(request, response, chain);

        Assert.assertNotNull("合法令牌应继续执行过滤链", chain.getRequest());
    }
}