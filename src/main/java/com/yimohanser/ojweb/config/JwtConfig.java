package com.yimohanser.ojweb.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "jwt")
@Data
public class JwtConfig {

    /**
     * 密钥
     */
    private String secretKey;

    /**
     * 过期时间
     */
    private long ttl;

    /**
     * token名称
     */
    private String tokenName;
}
