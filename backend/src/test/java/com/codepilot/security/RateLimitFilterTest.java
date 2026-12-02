package com.codepilot.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RateLimitFilterTest {

    @Test
    void tokenBucketLimitsAndRefills() {
        RateLimitFilter.TokenBucket bucket = new RateLimitFilter.TokenBucket(2, 0);
        assertThat(bucket.tryConsume(0)).isTrue();
        assertThat(bucket.tryConsume(0)).isTrue();
        assertThat(bucket.tryConsume(0)).isFalse();
        assertThat(bucket.tryConsume(30_000)).isTrue();
        assertThat(bucket.tryConsume(30_000)).isFalse();
    }
}
