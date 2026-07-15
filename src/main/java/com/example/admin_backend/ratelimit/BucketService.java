package com.example.admin_backend.ratelimit;

import com.example.admin_backend.config.RateLimiterConfig;
import io.github.bucket4j.*;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import io.lettuce.core.RedisClient;
import io.lettuce.core.codec.ByteArrayCodec;
import jakarta.annotation.PostConstruct;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.Supplier;

public class BucketService {
    private final RedisClient redisClient;
    private final RateLimiterConfig rateLimiterConfig;
    private ProxyManager<byte[]> proxyManager;

    public BucketService(RedisClient redisClient, RateLimiterConfig rateLimiterConfig) {
        this.redisClient = redisClient;
        this.rateLimiterConfig = rateLimiterConfig;
    }

    @PostConstruct
    public void init() {
        this.proxyManager = LettuceBasedProxyManager
                .builderFor(redisClient.connect(ByteArrayCodec.INSTANCE))
                .build();
    }

    //Списываем 1 токен из бакета который привязан к данному ip/
    public ConsumptionProbe tryConsume(String ip) {
        byte[] key = ("rate_bucket:" + ip).getBytes(StandardCharsets.UTF_8);
        var bucket = proxyManager.builder().build(key, configSupplier());
        return bucket.tryConsumeAndReturnRemaining(1);
    }

    private Supplier<BucketConfiguration> configSupplier() {
        return () -> BucketConfiguration.builder()
                .addLimit(Bandwidth.classic(
                        rateLimiterConfig.getCapacity(),
                        Refill.greedy(
                                rateLimiterConfig.getRefillTokens(),
                                Duration.ofSeconds(rateLimiterConfig.getRefillDurationSeconds())
                        )
                ))
                .build();
    }
}
