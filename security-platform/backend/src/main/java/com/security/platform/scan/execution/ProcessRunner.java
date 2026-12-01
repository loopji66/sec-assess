package com.security.platform.scan.execution;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class ProcessRunner {

    public enum Status { EXITED, TIMED_OUT }

    public record Result(
            Status status,
            Integer exitCode,
            long durationMillis,
            Path stdout,
            Path stderr) {}

    public Result run(List<String> command, Path workingDirectory,
                      Path logRoot, Duration timeout)
            throws IOException, InterruptedException {

        if (command.isEmpty() || timeout.toMillis() <= 0) {
            throw new IllegalArgumentException("Invalid command or timeout");
        }

        Path workDir = workingDirectory.toRealPath();
        if (!Files.isDirectory(workDir)) {
            throw new IllegalArgumentException("Invalid working directory");
        }

        Path runDir = Files.createTempDirectory(
                Files.createDirectories(logRoot.toAbsolutePath()), "process-");
        Path stdout = runDir.resolve("stdout.log");
        Path stderr = runDir.resolve("stderr.log");

        ProcessBuilder builder = new ProcessBuilder(List.copyOf(command));
        builder.directory(workDir.toFile());
        builder.redirectOutput(stdout.toFile());
        builder.redirectError(stderr.toFile());

        long start = System.nanoTime();
        Process process = builder.start();

        try {
            process.getOutputStream().close();
            boolean exited = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!exited) {
                terminate(process);
                process.waitFor(2, TimeUnit.SECONDS);
            }
            long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            return new Result(exited ? Status.EXITED : Status.TIMED_OUT,
                    exited ? process.exitValue() : null,
                    elapsed, stdout, stderr);
        } finally {
            if (process.isAlive()) {
                terminate(process);
            }
        }
    }

    private void terminate(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }
}
