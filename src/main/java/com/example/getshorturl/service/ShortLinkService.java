package com.example.getshorturl.service;

import com.example.getshorturl.entity.ShortLink;
import com.example.getshorturl.repository.ShortLinkRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.TimeUnit;

@Service
public class ShortLinkService {

    private final ShortLinkRepository repository;
    private final RedisTemplate<String, String> redisTemplate;

    public ShortLinkService(ShortLinkRepository repository,
                            RedisTemplate<String, String> redisTemplate) {
        this.repository = repository;
        this.redisTemplate = redisTemplate;
    }

    /**
     * 通过短码获取长链接（优先查 Redis）
     */
    // 查询短码对应长链接（GET 使用）
    public Optional<String> getLongUrl(String shortCode) {
        // 先查 Redis
        String cachedUrl = redisTemplate.opsForValue().get("shorturl:" + shortCode);
        if (cachedUrl != null) {
            return Optional.of(cachedUrl);
        }
        // 查数据库
        Optional<ShortLink> linkOpt = repository.findByShortCode(shortCode);
        // 回写 Redis
        linkOpt.ifPresent(link ->
                redisTemplate.opsForValue().set("shorturl:" + shortCode, link.getLongUrl(), 7, TimeUnit.DAYS)
        );
        return linkOpt.map(ShortLink::getLongUrl);
    }

    /**
     * 保存短链接（顺便写 Redis 缓存）
     */
    public ShortLink createShortLink(String longUrl) {
        String shortCode = generateShortCode();
        ShortLink link = new ShortLink();
        link.setShortCode(shortCode);
        link.setLongUrl(longUrl);

        repository.save(link);
        redisTemplate.opsForValue().set("shorturl:" + shortCode, longUrl, 7, TimeUnit.DAYS);

        return link;
    }

    // 简单的短码生成器（可以改成更复杂的算法）
    private String generateShortCode() {
        String chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < 6; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }
}