package com.recycleconnect;

import com.recycleconnect.config.ServiceRegistry;
import com.recycleconnect.controllers.AuthServlet;
import com.recycleconnect.controllers.HealthServlet;
import com.recycleconnect.filters.AuthenticationFilter;
import com.recycleconnect.filters.CsrfFilter;
import com.recycleconnect.models.User;
import com.recycleconnect.enums.AccountStatus;
import com.recycleconnect.enums.UserRole;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ServletFilterMockitoTest {
    private ServiceRegistry registry;

    @BeforeEach
    void setUp() throws Exception {
        registry = TestDatabaseHelper.createTestRegistry();
    }

    @AfterEach
    void tearDown() {
        if (registry != null) {
            registry.close();
        }
    }

    @Test
    void healthServletReturns200ConnectedJson() throws Exception {
        HealthServlet servlet = new HealthServlet();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        ServletContext ctx = mock(ServletContext.class);

        when(req.getServletContext()).thenReturn(ctx);
        when(ctx.getAttribute(ServiceRegistry.CONTEXT_ATTR)).thenReturn(registry);

        StringWriter sw = new StringWriter();
        when(resp.getWriter()).thenReturn(new PrintWriter(sw));

        // Invoke protected doGet via subclass or reflection
        var method = HealthServlet.class.getDeclaredMethod("doGet", HttpServletRequest.class, HttpServletResponse.class);
        method.setAccessible(true);
        method.invoke(servlet, req, resp);

        verify(resp).setStatus(200);
        String json = sw.toString();
        assertTrue(json.contains("\"success\":true"));
        assertTrue(json.contains("\"database\":\"CONNECTED\""));
    }

    @Test
    void authenticationFilterBlocksUnauthenticatedProtectedRouteAndNonAdminRoutes() throws Exception {
        AuthenticationFilter filter = new AuthenticationFilter();
        ServletContext ctx = mock(ServletContext.class);
        when(ctx.getAttribute(ServiceRegistry.CONTEXT_ATTR)).thenReturn(registry);

        // 1. Unauthenticated request to /api/materials/my-listings -> 401
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(req.getServletContext()).thenReturn(ctx);
        when(req.getContextPath()).thenReturn("");
        when(req.getRequestURI()).thenReturn("/api/materials/my-listings");
        when(req.getMethod()).thenReturn("GET");
        StringWriter sw = new StringWriter();
        when(resp.getWriter()).thenReturn(new PrintWriter(sw));

        filter.doFilter(req, resp, chain);
        verify(resp).setStatus(401);
        verify(chain, never()).doFilter(req, resp);

        // 2. Non-admin accessing /api/admin/dashboard -> 403
        User collector = new User();
        collector.setRole(UserRole.INDIVIDUAL_COLLECTOR);
        collector.setFullName("Collector");
        collector.setEmail("col@example.et");
        collector.setPasswordHash("hash");
        collector.setAccountStatus(AccountStatus.ACTIVE);
        User created = registry.getUserRepository().create(collector);

        HttpSession session = mock(HttpSession.class);
        when(session.getAttribute(AuthenticationFilter.SESSION_USER_ID)).thenReturn(created.getId());

        HttpServletRequest adminReq = mock(HttpServletRequest.class);
        HttpServletResponse adminResp = mock(HttpServletResponse.class);
        when(adminReq.getServletContext()).thenReturn(ctx);
        when(adminReq.getSession(false)).thenReturn(session);
        when(adminReq.getContextPath()).thenReturn("");
        when(adminReq.getRequestURI()).thenReturn("/api/admin/dashboard");
        when(adminReq.getMethod()).thenReturn("GET");
        StringWriter swAdmin = new StringWriter();
        when(adminResp.getWriter()).thenReturn(new PrintWriter(swAdmin));

        filter.doFilter(adminReq, adminResp, chain);
        verify(adminResp).setStatus(403);
    }

    @Test
    void csrfFilterBlocksAuthenticatedPostWithoutValidToken() throws Exception {
        CsrfFilter csrfFilter = new CsrfFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getMethod()).thenReturn("POST");
        when(req.getContextPath()).thenReturn("");
        when(req.getRequestURI()).thenReturn("/api/materials");
        when(req.getAttribute(AuthenticationFilter.REQ_AUTH_USER)).thenReturn(new User());
        when(req.getSession(false)).thenReturn(null);

        StringWriter sw = new StringWriter();
        when(resp.getWriter()).thenReturn(new PrintWriter(sw));

        csrfFilter.doFilter(req, resp, chain);
        verify(resp).setStatus(403);
        verify(chain, never()).doFilter(req, resp);
    }
}
