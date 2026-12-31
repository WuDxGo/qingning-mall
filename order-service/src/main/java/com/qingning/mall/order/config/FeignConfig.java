package com.qingning.mall.order.config;

import com.qingning.mall.common.web.BusinessException;
import com.qingning.mall.common.web.ErrorResponse;
import feign.RequestInterceptor;
import feign.codec.ErrorDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 商品服务的库存变更接口需要登录态，把当前请求的 Authorization 透传给下游；
 * 下游的 4xx 业务错误按统一错误体还原，5xx 统一视为下游不可用。
 */
@Configuration
public class FeignConfig {

    private static final Logger log = LoggerFactory.getLogger(FeignConfig.class);

    @Bean
    public RequestInterceptor authorizationForwardingInterceptor() {
        return template -> {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return;
            }
            String authorization = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
            if (authorization != null && !authorization.isBlank()) {
                template.header(HttpHeaders.AUTHORIZATION, authorization);
            }
        };
    }

    @Bean
    public ErrorDecoder errorDecoder(ObjectMapper objectMapper) {
        return (methodKey, response) -> {
            int status = response.status();
            if (status >= 400 && status < 500) {
                return toBusinessException(objectMapper, response, status);
            }
            log.warn("Product service failed: {} -> HTTP {}", methodKey, status);
            return new BusinessException(HttpStatus.BAD_GATEWAY, "商品服务暂时不可用，请稍后再试");
        };
    }

    private BusinessException toBusinessException(ObjectMapper objectMapper, feign.Response response, int status) {
        String message = readMessage(objectMapper, response);
        HttpStatus httpStatus = HttpStatus.resolve(status);
        return new BusinessException(httpStatus == null ? HttpStatus.BAD_REQUEST : httpStatus, message);
    }

    private String readMessage(ObjectMapper objectMapper, feign.Response response) {
        try {
            if (response.body() == null) {
                return "商品服务请求失败";
            }
            String body = new String(response.body().asInputStream().readAllBytes(), StandardCharsets.UTF_8);
            ErrorResponse error = objectMapper.readValue(body, ErrorResponse.class);
            return error.message() == null || error.message().isBlank() ? "商品服务请求失败" : error.message();
        } catch (IOException | RuntimeException ex) {
            log.warn("Unable to decode product service error body", ex);
            return "商品服务请求失败";
        }
    }
}
