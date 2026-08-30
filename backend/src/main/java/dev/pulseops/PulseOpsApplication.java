package dev.pulseops;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@SpringBootApplication
@EnableScheduling
public class PulseOpsApplication {
    public static void main(String[] args) {
        System.setProperty("java.net.preferIPv4Stack", "true");
        configureRenderDatabaseUrl();
        configureRenderRedisUrl();
        SpringApplication.run(PulseOpsApplication.class, args);
    }

    private static void configureRenderDatabaseUrl() {
        String databaseUrl = System.getenv("DATABASE_URL");
        if (databaseUrl == null || databaseUrl.isBlank() || !databaseUrl.startsWith("postgres")) {
            return;
        }

        URI uri = URI.create(databaseUrl);
        String host = uri.getHost();
        String[] userInfo = uri.getUserInfo() == null ? new String[0] : uri.getUserInfo().split(":", 2);
        if (host != null && host.startsWith("db.") && host.endsWith(".supabase.co")) {
            String ref = host.substring(3, host.length() - ".supabase.co".length());
            host = "aws-0-ap-south-1.pooler.supabase.com";
            if (userInfo.length > 0 && "postgres".equals(userInfo[0])) {
                userInfo[0] = "postgres." + ref;
            }
        }
        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        String jdbcUrl = "jdbc:postgresql://" + host + ":" + port + uri.getPath();

        if (uri.getQuery() != null && !uri.getQuery().isBlank()) {
            jdbcUrl += "?" + uri.getQuery();
        }
        if (requiresSsl(uri) && (uri.getQuery() == null || !uri.getQuery().contains("sslmode"))) {
            jdbcUrl += (jdbcUrl.contains("?") ? "&" : "?") + "sslmode=require";
        }

        String username = userInfo.length > 0 ? decode(userInfo[0]) : null;
        String password = userInfo.length > 1 ? decode(userInfo[1]) : null;

        if (host != null && host.contains("supabase")) {
            ensurePulseopsSchema(jdbcUrl, username, password);
            jdbcUrl += (jdbcUrl.contains("?") ? "&" : "?") + "currentSchema=pulseops";
            System.setProperty("spring.jpa.properties.hibernate.default_schema", "pulseops");
            System.setProperty("hibernate.hbm2ddl.create_namespaces", "true");
        }

        System.setProperty("spring.datasource.url", jdbcUrl);
        if (username != null) {
            System.setProperty("spring.datasource.username", username);
        }
        if (password != null) {
            System.setProperty("spring.datasource.password", password);
        }
    }

    private static boolean requiresSsl(URI uri) {
        String host = uri.getHost();
        return host != null && !host.equals("localhost") && !host.equals("postgres");
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static void ensurePulseopsSchema(String jdbcUrl, String username, String password) {
        try {
            Class.forName("org.postgresql.Driver");
            try (var conn = java.sql.DriverManager.getConnection(jdbcUrl, username, password);
                 var st = conn.createStatement()) {
                st.execute("CREATE SCHEMA IF NOT EXISTS pulseops");
            }
        } catch (Exception e) {
            System.err.println("Postgres startup check failed: " + e.getMessage());
            throw new IllegalStateException("Postgres startup check failed", e);
        }
    }

    private static void configureRenderRedisUrl() {
        String redisUrl = System.getenv("REDIS_URL");
        if (redisUrl == null || redisUrl.isBlank() || !redisUrl.startsWith("redis")) {
            return;
        }

        URI uri = URI.create(redisUrl);
        if (uri.getHost() != null && uri.getHost().startsWith("red-") && !uri.getHost().contains(".")) {
            redisUrl = redisUrl.replaceFirst("^rediss://", "redis://");
            System.setProperty("spring.data.redis.ssl.enabled", "false");
        }
        System.setProperty("spring.data.redis.url", redisUrl);
    }
}
