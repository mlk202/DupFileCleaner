package com.dupfilecleaner.server.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Render (ve benzeri servisler) veritabanı adresini şu biçimde verir:
 *   postgresql://kullanici:sifre@sunucu:5432/veritabani
 * Java ise "jdbc:postgresql://sunucu:5432/veritabani" biçimini bekler.
 * DATABASE_URL ortam değişkeni varsa bu sınıf dönüştürmeyi yapar ve PostgreSQL'e bağlanır;
 * yoksa uygulama varsayılan H2 dosya veritabanını kullanır.
 */
@Configuration
@ConditionalOnExpression("!'${DATABASE_URL:}'.isEmpty()")
public class DatabaseUrlConfig {

    @Bean
    public DataSource dataSource(@Value("${DATABASE_URL}") String databaseUrl) {
        URI uri = URI.create(databaseUrl.replaceFirst("^postgres(ql)?://", "http://"));

        String username = "";
        String password = "";
        if (uri.getRawUserInfo() != null) {
            String[] parts = uri.getRawUserInfo().split(":", 2);
            username = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            if (parts.length > 1) password = URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
        }
        String port = uri.getPort() > 0 ? ":" + uri.getPort() : "";
        String jdbcUrl = "jdbc:postgresql://" + uri.getHost() + port + uri.getPath();

        return DataSourceBuilder.create()
                .driverClassName("org.postgresql.Driver")
                .url(jdbcUrl)
                .username(username)
                .password(password)
                .build();
    }
}
