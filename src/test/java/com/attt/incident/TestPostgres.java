package com.attt.incident;

import org.testcontainers.containers.PostgreSQLContainer;

public record TestPostgres(String url, String username, String password) {
    private static final class Instance {
        private static final TestPostgres DATABASE = start();
    }

    public static TestPostgres database() {
        return Instance.DATABASE;
    }

    public String getJdbcUrl() { return url; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }

    private static TestPostgres start() {
        String url = System.getenv("INCIDENT_TEST_POSTGRES_URL");
        if (url != null && !url.isBlank()) {
            return new TestPostgres(url, System.getenv("INCIDENT_TEST_POSTGRES_USER"),
                    System.getenv("INCIDENT_TEST_POSTGRES_PASSWORD"));
        }
        var container = new PostgreSQLContainer<>("postgres:15-alpine")
                .withDatabaseName("test_db").withUsername("test").withPassword("test");
        container.start();
        return new TestPostgres(container.getJdbcUrl(), container.getUsername(), container.getPassword());
    }
}
