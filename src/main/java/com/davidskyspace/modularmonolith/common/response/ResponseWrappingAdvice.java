package com.davidskyspace.modularmonolith.common.response;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * Wraps every controller response in {@link ApiResponse}, matching the NestJS
 * template's response.interceptor.ts. Actuator/Swagger/H2-console paths and
 * already-wrapped bodies are passed through untouched.
 */
@RestControllerAdvice
public class ResponseWrappingAdvice implements ResponseBodyAdvice<Object> {

    private final ObjectMapper objectMapper;

    public ResponseWrappingAdvice(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType, ServerHttpRequest request,
            ServerHttpResponse response) {

        String path = request.getURI().getPath();
        if (path.startsWith("/actuator") || path.startsWith("/v3/api-docs") || path.startsWith("/swagger-ui")
                || path.startsWith("/h2-console")) {
            return body;
        }

        if (body instanceof ApiResponse<?>) {
            return body;
        }

        // String-returning controller methods go through StringHttpMessageConverter,
        // which would ClassCastException on a non-String return value — serialize manually.
        if (returnType.getParameterType() == String.class) {
            try {
                return objectMapper.writeValueAsString(ApiResponse.success(body));
            } catch (Exception e) {
                throw new IllegalStateException("Failed to wrap String response body", e);
            }
        }

        return ApiResponse.success(body);
    }
}
