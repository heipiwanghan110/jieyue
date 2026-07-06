package com.jieyue.ordercommission.auth;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TokenAuthenticationFilterTest {

    @Test
    void resolvesBearerAuthorizationHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer abc-token");

        assertEquals("abc-token", TokenAuthenticationFilter.resolveToken(request));
    }

    @Test
    void resolvesXAuthTokenHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Auth-Token", "header-token");

        assertEquals("header-token", TokenAuthenticationFilter.resolveToken(request));
    }

    @Test
    void resolvesAccessTokenQueryParameter() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("access_token", "query-token");

        assertEquals("query-token", TokenAuthenticationFilter.resolveToken(request));
    }

    @Test
    void returnsNullWhenNoTokenProvided() {
        assertNull(TokenAuthenticationFilter.resolveToken(new MockHttpServletRequest()));
    }
}
