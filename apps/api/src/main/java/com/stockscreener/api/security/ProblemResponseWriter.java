package com.stockscreener.api.security;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public final class ProblemResponseWriter {
    private ProblemResponseWriter() {
    }

    public static void write(HttpServletResponse response, int status, String code, String detail) throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        String safeDetail = detail.replace("\\", "\\\\").replace("\"", "\\\"");
        response.getWriter().write("{\"status\":" + status + ",\"code\":\"" + code + "\",\"detail\":\"" + safeDetail + "\"}");
    }
}
