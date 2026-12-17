package com.recycleconnect.utils;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.recycleconnect.dto.ApiResponse;
import com.recycleconnect.exceptions.AppException;
import com.recycleconnect.exceptions.BadRequestException;
import com.recycleconnect.exceptions.ValidationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;

public final class JsonUtil {
    private static final Logger log = LoggerFactory.getLogger(JsonUtil.class);
    private static final ObjectMapper MAPPER = createMapper();

    private JsonUtil() {
    }

    private static ObjectMapper createMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        return mapper;
    }

    public static ObjectMapper mapper() {
        return MAPPER;
    }

    public static <T> T readBody(HttpServletRequest req, Class<T> clazz) {
        try (InputStream in = req.getInputStream()) {
            if (in == null) {
                throw new BadRequestException("Request body is required");
            }
            byte[] bytes = in.readAllBytes();
            if (bytes.length == 0) {
                throw new BadRequestException("Request body cannot be empty");
            }
            return MAPPER.readValue(bytes, clazz);
        } catch (AppException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new BadRequestException("Invalid JSON payload");
        }
    }

    public static void writeJson(HttpServletResponse resp, int statusCode, Object body) throws IOException {
        resp.setStatus(statusCode);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(resp.getWriter(), body);
    }

    public static <T> void writeSuccess(HttpServletResponse resp, int statusCode, String message, T data) throws IOException {
        writeJson(resp, statusCode, ApiResponse.ok(message, data));
    }

    public static void writeError(HttpServletResponse resp, Throwable ex) throws IOException {
        if (ex instanceof ValidationException vex) {
            writeJson(resp, vex.getStatusCode(), ApiResponse.validationError(vex.getMessage(), vex.getFieldErrors()));
        } else if (ex instanceof AppException aex) {
            writeJson(resp, aex.getStatusCode(), ApiResponse.error(aex.getMessage()));
        } else {
            log.error("Unhandled server error", ex);
            writeJson(resp, 500, ApiResponse.error("An unexpected internal error occurred"));
        }
    }
}
