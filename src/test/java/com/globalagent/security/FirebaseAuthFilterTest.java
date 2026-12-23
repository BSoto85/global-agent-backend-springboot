package com.globalagent.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class FirebaseAuthFilterTest {

    private final FirebaseAuthFilter filter = new FirebaseAuthFilter();

    @Test
    void letsOptionsRequestsThrough() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/profile/1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void letsLeaderboardThroughWithoutToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/stats/leaderboard");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void letsWeeklyLeaderboardThroughWithoutToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/stats/leaderboard/weekly");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void rejectsRequestWithoutAuthorizationHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/profile/1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("No token provided");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void rejectsNonBearerAuthorizationHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/profile/1");
        request.addHeader("Authorization", "Basic dXNlcjpwYXNz");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void acceptsValidFirebaseToken() throws Exception {
        FirebaseAuth firebaseAuth = mock(FirebaseAuth.class);
        FirebaseToken decoded = mock(FirebaseToken.class);
        when(firebaseAuth.verifyIdToken("good-token")).thenReturn(decoded);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/profile/1");
        request.addHeader("Authorization", "Bearer good-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        try (MockedStatic<FirebaseAuth> statics = mockStatic(FirebaseAuth.class)) {
            statics.when(FirebaseAuth::getInstance).thenReturn(firebaseAuth);
            filter.doFilter(request, response, chain);
        }

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(request.getAttribute("firebaseUser")).isSameAs(decoded);
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void rejectsInvalidFirebaseToken() throws Exception {
        FirebaseAuth firebaseAuth = mock(FirebaseAuth.class);
        FirebaseAuthException failure = mock(FirebaseAuthException.class);
        when(firebaseAuth.verifyIdToken("bad-token")).thenThrow(failure);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/profile/1");
        request.addHeader("Authorization", "Bearer bad-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        try (MockedStatic<FirebaseAuth> statics = mockStatic(FirebaseAuth.class)) {
            statics.when(FirebaseAuth::getInstance).thenReturn(firebaseAuth);
            filter.doFilter(request, response, chain);
        }

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("Invalid Token");
        assertThat(chain.getRequest()).isNull();
    }
}