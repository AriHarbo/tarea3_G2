package com.example.menu.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Application settings, bound from the {@code app.*} keys of {@code application.yml}. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Cors cors, Auth auth, RateLimit rateLimit) {

    /** Allowed origins, comma separated (empty: none). */
    public record Cors(String origins) {}

    /** Token lifetimes in seconds and the signing key. The key never appears in {@code toString()}. */
    public record Auth(long authTokenTtlSeconds, long accessTokenTtlSeconds, String jwtSecret) {
        @Override
        public String toString() {
            return "Auth[authTokenTtlSeconds=" + authTokenTtlSeconds
                    + ", accessTokenTtlSeconds=" + accessTokenTtlSeconds + ", jwtSecret hidden]";
        }
    }

    /** Attempts allowed per window, window size and block time, in seconds. */
    public record RateLimit(int max, long windowSeconds, long blockSeconds) {}
}
