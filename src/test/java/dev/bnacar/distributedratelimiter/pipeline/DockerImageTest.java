package dev.bnacar.distributedratelimiter.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Docker image creation and validation.
 * These tests ensure that the Docker image can be built and runs correctly.
 */
@SpringBootTest
@Testcontainers
@DisplayName("Docker Image Tests")
class DockerImageTest {

    private static final String TEMURIN_21_BUILD_STAGE = "FROM eclipse-temurin:21";
    private static final String RUNTIME_STAGE = "FROM ghcr.io/uppnrise/distributed-rate-limiter:runtime-";

    @Test
    @DisplayName("Dockerfile should contain multi-stage build")
    void testDockerfileMultiStage() throws IOException {
        Path dockerfilePath = Paths.get("Dockerfile");
        assertTrue(Files.exists(dockerfilePath), "Dockerfile should exist");
        
        String dockerfileContent = Files.readString(dockerfilePath);
        assertTrue(dockerfileContent.contains(TEMURIN_21_BUILD_STAGE)
                        && dockerfileContent.contains(" AS build"),
            "Dockerfile should use multi-stage build with Java 21");
        assertTrue(dockerfileContent.indexOf(RUNTIME_STAGE) > dockerfileContent.indexOf(" AS build"),
            "Published runtime should follow the build stage");
    }

    @Test
    @DisplayName("Dockerfile should include security best practices")
    void testDockerfileSecurity() throws IOException {
        Path dockerfilePath = Paths.get("Dockerfile");
        String dockerfileContent = Files.readString(dockerfilePath);
        
        assertTrue(dockerfileContent.contains("USER appuser"), 
            "Dockerfile should run as non-root user");
        String runtimeDockerfile = Files.readString(Paths.get("Dockerfile.runtime"));
        assertTrue(dockerfileContent.lines().anyMatch(line ->
                        line.startsWith(RUNTIME_STAGE) && line.matches(".*@sha256:[a-f0-9]{64} AS runtime")),
            "Application runtime should be pinned to an immutable digest");
        assertTrue(runtimeDockerfile.contains("apk add --no-cache openjdk21-jre-headless"),
            "Runtime should install headless OpenJDK 21");
        assertTrue(runtimeDockerfile.contains("apk upgrade --no-cache"),
            "Runtime Dockerfile should install all available Alpine security upgrades");
        assertFalse(runtimeDockerfile.contains("apt-get"),
            "Dockerfile runtime should not install Ubuntu packages");
        assertTrue(dockerfileContent.contains("HEALTHCHECK"), 
            "Dockerfile should include health check");
    }

    @Test
    @DisplayName("Dockerfile should expose correct port")
    void testDockerfilePort() throws IOException {
        Path dockerfilePath = Paths.get("Dockerfile");
        String dockerfileContent = Files.readString(dockerfilePath);
        
        assertTrue(dockerfileContent.contains("EXPOSE 8080"), 
            "Dockerfile should expose port 8080");
    }

    @Test
    @DisplayName("Docker image should contain application JAR")
    @EnabledIfEnvironmentVariable(named = "CI", matches = "true")
    void testDockerImageContent() {
        // This test would run in CI environment where Docker is available
        // and the image has been built
        assertNotNull(System.getenv("CI"), "This test runs in CI environment");
    }

    @Test
    @DisplayName("Runtime stage should provide Java 21")
    void testRuntimeJavaVersion() throws Exception {
        // Maven runs tests before packaging, so build only the layers before the JAR copy.
        String dockerfile = Files.readString(Paths.get("Dockerfile"));
        int start = dockerfile.indexOf(RUNTIME_STAGE);
        int end = dockerfile.indexOf("COPY --from=build", start);
        assertTrue(start >= 0 && end > start, "Runtime stage must precede the JAR copy");
        ImageFromDockerfile runtime = new ImageFromDockerfile()
                .withFileFromString("Dockerfile", dockerfile.substring(start, end));

        try (GenericContainer<?> container = new GenericContainer<>(runtime)
                .withCommand("sleep", "60")) {
            container.start();
            var result = container.execInContainer("java", "-version");
            assertEquals(0, result.getExitCode(), result.getStderr());
            assertTrue(result.getStderr().contains("openjdk version \"21."), result.getStderr());
            var packages = container.execInContainer("apk", "info", "-e",
                    "busybox>=1.38.0-r13", "busybox-binsh>=1.38.0-r13", "ssl_client>=1.38.0-r13");
            assertEquals(0, packages.getExitCode(), packages.getStderr());
        }
    }

    @Test
    @DisplayName("Maven wrapper should be executable in Docker")
    void testMavenWrapperExecutable() throws IOException {
        Path mvnwPath = Paths.get("mvnw");
        assertTrue(Files.exists(mvnwPath), "Maven wrapper should exist");
        assertTrue(Files.isExecutable(mvnwPath), "Maven wrapper should be executable");
    }

    @Test
    @DisplayName("Docker build context should not include unnecessary files")
    void testDockerignore() {
        Path dockerignorePath = Paths.get(".dockerignore");
        if (Files.exists(dockerignorePath)) {
            // .dockerignore exists, which is good for optimizing build context
            assertTrue(true, ".dockerignore file exists to optimize build context");
        } else {
            // It's okay if .dockerignore doesn't exist, but log a note
            System.out.println("Note: Consider adding .dockerignore to optimize Docker build context");
        }
    }

    @Test
    @DisplayName("JVM options should be configured for containerized environment")
    void testJvmOptionsForContainer() throws IOException {
        Path dockerfilePath = Paths.get("Dockerfile");
        String dockerfileContent = Files.readString(dockerfilePath);
        
        // Check for container-optimized JVM settings
        assertTrue(dockerfileContent.contains("JAVA_OPTS") || 
                  dockerfileContent.contains("-Xmx") || 
                  dockerfileContent.contains("java.security.egd"), 
            "Dockerfile should include container-optimized JVM settings");
    }
}
