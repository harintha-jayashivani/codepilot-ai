package com.codepilot.analysis.staticanalysis;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Runs an external analyser binary on a temporary copy of the source. The tool is invoked
 * directly (no shell), with a timeout and a scrubbed environment. The analysed code is never executed.
 */
@Component
public class ExternalToolRunner {

    private static final Logger log = LoggerFactory.getLogger(ExternalToolRunner.class);
    private final Map<String, Boolean> availability = new ConcurrentHashMap<>();

    public record ToolResult(int exitCode, String stdout) { }

    public boolean isAvailable(String executable) {
        return availability.computeIfAbsent(executable, exe -> {
            try {
                Process p = new ProcessBuilder(exe, "--version").redirectErrorStream(true).start();
                boolean done = p.waitFor(10, TimeUnit.SECONDS);
                if (!done) {
                    p.destroyForcibly();
                    return false;
                }
                return p.exitValue() == 0;
            } catch (IOException ex) {
                return false;
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return false;
            }
        });
    }

    /**
     * Writes {@code content} to {@code fileName} inside a fresh temp directory and runs the command.
     * The token {@code {file}} in {@code args} is replaced with the file path.
     */
    public Optional<ToolResult> run(String fileName, String content, List<String> args, int timeoutSeconds) {
        Path dir = null;
        try {
            dir = Files.createTempDirectory("codepilot-analysis-");
            String safeName = Path.of(fileName).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
            Path file = dir.resolve(safeName);
            Files.writeString(file, content, StandardCharsets.UTF_8);
            List<String> command = new ArrayList<>();
            for (String arg : args) {
                command.add(arg.replace("{file}", file.toString()));
            }
            ProcessBuilder pb = new ProcessBuilder(command).directory(dir.toFile());
            Map<String, String> env = pb.environment();
            env.keySet().removeIf(k -> !(k.equals("PATH") || k.equals("HOME") || k.equals("LANG") || k.startsWith("LC_")));
            env.put("SEMGREP_SEND_METRICS", "off");
            Path out = dir.resolve(".stdout");
            pb.redirectOutput(out.toFile());
            pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            Process process = pb.start();
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                log.warn("External tool {} timed out", args.get(0));
                return Optional.empty();
            }
            return Optional.of(new ToolResult(process.exitValue(), Files.readString(out, StandardCharsets.UTF_8)));
        } catch (IOException ex) {
            log.warn("External tool {} failed: {}", args.get(0), ex.getMessage());
            return Optional.empty();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } finally {
            deleteQuietly(dir);
        }
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (var paths = Files.walk(dir)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // best effort cleanup of temp files
                }
            });
        } catch (IOException ignored) {
            // best effort cleanup of temp files
        }
    }
}
