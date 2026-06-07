package com.tradingbot.system;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class DatabaseConnectivityService {

    private static final Pattern JDBC_HOST = Pattern.compile("jdbc:postgresql://([^/:]+)");
    private static final Pattern JDBC_DB = Pattern.compile("jdbc:postgresql://[^/]+/([^?]+)");

    private final DataSource dataSource;

    @Value("${spring.datasource.url:}")
    private String datasourceUrl;

    @Value("${db.remote.host:}")
    private String configuredRemoteHost;

    public DbTestResult test() {
        String host = resolveHost();
        String database = resolveDatabase();
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {

            String serverTime;
            String postgresVersion;
            try (ResultSet nowRs = statement.executeQuery("SELECT now()")) {
                nowRs.next();
                serverTime = nowRs.getString(1);
            }
            try (ResultSet verRs = statement.executeQuery("SELECT version()")) {
                verRs.next();
                postgresVersion = verRs.getString(1);
            }

            return DbTestResult.connected(host, database, serverTime, postgresVersion);
        } catch (Exception ex) {
            log.debug("Database connectivity test failed for {}: {}", host, ex.getMessage());
            return DbTestResult.failed(host, database, ex.getMessage());
        }
    }

    private String resolveHost() {
        if (configuredRemoteHost != null && !configuredRemoteHost.isBlank()) {
            return configuredRemoteHost;
        }
        Matcher m = JDBC_HOST.matcher(datasourceUrl != null ? datasourceUrl : "");
        return m.find() ? m.group(1) : "unknown";
    }

    private String resolveDatabase() {
        Matcher m = JDBC_DB.matcher(datasourceUrl != null ? datasourceUrl : "");
        return m.find() ? m.group(1) : "unknown";
    }
}
