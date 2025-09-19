package com.example.getshorturl.controller;

import com.example.getshorturl.dao.UrlRequest;
import com.example.getshorturl.entity.ShortLink;
import com.example.getshorturl.service.ShortLinkService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/v1/links")
public class ShortLinkController {

    private final ShortLinkService service;
    private final RedisTemplate<String, String> redisTemplate;

    public ShortLinkController(ShortLinkService service, RedisTemplate<String, String> redisTemplate) {
        this.service = service;
        this.redisTemplate = redisTemplate;
    }
// POST 创建短链接
    @PostMapping
    public ResponseEntity<?> create(@RequestBody UrlRequest request, HttpServletRequest httpRequest) {
        // 限流逻辑
        String clientIp = httpRequest.getRemoteAddr();
        String key = "rate_limit:" + clientIp;

        // 自增访问次数
        Long count = redisTemplate.opsForValue().increment(key);

        if (count == 1) {
            // 第一次请求时，设置 1 分钟过期
            redisTemplate.expire(key, 1, TimeUnit.MINUTES);
        }

        if (count != null && count > 10) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Rate limit exceeded. Try again later."));
        }

        ShortLink link = service.createShortLink(request.getUrl());
        return ResponseEntity.ok(Map.of(
                "short_code", link.getShortCode(),
                "short_url", "http://localhost:8080/" + link.getShortCode()
        ));
    }

}
