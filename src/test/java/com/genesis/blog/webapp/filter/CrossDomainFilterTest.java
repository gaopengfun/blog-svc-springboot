package com.genesis.blog.webapp.filter;

import org.junit.Assert;
import org.junit.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

public class CrossDomainFilterTest {

    private final CrossDomainFilter filter = new CrossDomainFilter();

    @Test
    public void shouldAddBaselineSecurityHeaders() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/article/getSimple");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        Assert.assertEquals("nosniff", response.getHeader("X-Content-Type-Options"));
        Assert.assertEquals("DENY", response.getHeader("X-Frame-Options"));
        Assert.assertEquals("strict-origin-when-cross-origin", response.getHeader("Referrer-Policy"));
    }

    @Test
    public void shouldAllowWwwOrigin() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/article/getSimple");
        request.addHeader("Origin", "https://www.gaopeng.fun");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        Assert.assertEquals("https://www.gaopeng.fun", response.getHeader("Access-Control-Allow-Origin"));
        Assert.assertEquals("Origin", response.getHeader("Vary"));
    }

    @Test
    public void shouldNotReflectUnknownOrigin() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/article/getSimple");
        request.addHeader("Origin", "https://evil.example");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        Assert.assertNull(response.getHeader("Access-Control-Allow-Origin"));
    }
}