package com.xsdq.verification;

import static org.junit.Assert.assertTrue;

import com.xsdq.polaris.PolarisApplication;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.UUID;

final class IsolatedApplication {
    private IsolatedApplication() {}

    static ConfigurableApplicationContext start(Class<?>... extra) {
        int mysql = Integer.parseInt(System.getenv("POLARIS_TEST_MYSQL_PORT"));
        int redis = Integer.parseInt(System.getenv("POLARIS_TEST_REDIS_PORT"));
        String password = System.getenv("POLARIS_TEST_PASSWORD");
        assertTrue(mysql > 0 && mysql <= 65535 && mysql != 3306);
        assertTrue(redis > 0 && redis <= 65535 && redis != 6379);
        assertTrue(password != null && !password.isBlank());
        return new SpringApplicationBuilder(PolarisApplication.class)
                .sources(extra)
                .run(
                        "--server.port=0",
                        "--server.address=127.0.0.1",
                        "--spring.datasource.url=jdbc:mysql://127.0.0.1:"
                                + mysql
                                + "/polaris?useSSL=false&allowPublicKeyRetrieval=true",
                        "--spring.datasource.username=root",
                        "--spring.datasource.password=" + password,
                        "--spring.data.redis.url=redis://127.0.0.1:" + redis,
                        "--polaris.audit.trusted-proxies=127.0.0.1/32",
                        "--polaris.audit.ipv4-xdb="
                                + System.getenv().getOrDefault("POLARIS_TEST_XDB", ""),
                        "--spring.data.redis.password=",
                        "--polaris.cleanup.poll-ms=3600000",
                        "--mybatis-plus.mapper-locations=classpath:/mapper/**.xml,classpath:/verification/Probe.xml",
                        "--polaris.security.token.signing-key=" + UUID.randomUUID());
    }
}
