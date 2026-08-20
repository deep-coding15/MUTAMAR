package com.mutamar.common.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
public class SwaggerUiScriptFilter extends OncePerRequestFilter {

    private static final Set<String> SWAGGER_PATHS = Set.of(
            "/swagger-ui/index.html",
            "/swagger-ui.html"
    );

    private static final String SCRIPT_TAG =
            "<script src=\"/swagger-quick-auth.js\"></script>";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        if (SWAGGER_PATHS.stream().noneMatch(path::endsWith)) {
            chain.doFilter(request, response);
            return;
        }

        ContentCachingResponseWrapper wrapper = new ContentCachingResponseWrapper(response);
        chain.doFilter(request, wrapper);

        byte[] raw = wrapper.getContentAsByteArray();
        String html = new String(raw, StandardCharsets.UTF_8);

        if (html.contains("</body>")) {
            html = html.replace("</body>", SCRIPT_TAG + "</body>");
        }

        byte[] modified = html.getBytes(StandardCharsets.UTF_8);
        response.setContentLength(modified.length);
        response.getOutputStream().write(modified);
    }
}
