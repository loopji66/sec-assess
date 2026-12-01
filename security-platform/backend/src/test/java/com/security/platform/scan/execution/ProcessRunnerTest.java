package com.security.platform.scan.execution;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ProcessRunnerTest {
    @TempDir Path temp;
    private final ProcessRunner runner = new ProcessRunner();

    private List<String> command(String mode) throws Exception {
        String exe = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
        String java = Path.of(System.getProperty("java.home"), "bin", exe).toString();
        String classes = Path.of(Fixture.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        return List.of(java, "-cp", classes, Fixture.class.getName(), mode);
    }

    @Test void capturesOutputAndZeroExitCode() throws Exception {
        var result = runner.run(command("0"), temp, temp, Duration.ofSeconds(15));
        assertEquals(ProcessRunner.Status.EXITED, result.status());
        assertEquals(Integer.valueOf(0), result.exitCode());
        assertTrue(Files.readString(result.stdout()).contains("stdout-marker"));
        assertTrue(Files.readString(result.stderr()).contains("stderr-marker"));
    }

    @Test void preservesNonzeroExitCode() throws Exception {
        var result = runner.run(command("7"), temp, temp, Duration.ofSeconds(15));
        assertEquals(ProcessRunner.Status.EXITED, result.status());
        assertEquals(Integer.valueOf(7), result.exitCode());
    }

    @Test void detectsTimeout() throws Exception {
        var result = runner.run(command("wait"), temp, temp, Duration.ofSeconds(1));
        assertEquals(ProcessRunner.Status.TIMED_OUT, result.status());
        assertNull(result.exitCode());
    }

    @Test void missingExecutableThrowsIOException() {
        assertThrows(IOException.class, () -> runner.run(
                List.of(temp.resolve("nonexistent-executable").toString()),
                temp, temp, Duration.ofSeconds(1)));
    }

    public static class Fixture {
        public static void main(String[] args) throws InterruptedException {
            if (args[0].equals("wait")) {
                Thread.sleep(30_000);
                return;
            }
            System.out.println("stdout-marker");
            System.err.println("stderr-marker");
            System.exit(Integer.parseInt(args[0]));
        }
    }
}
