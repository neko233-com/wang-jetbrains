package com.neko233.wang;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

final class WangFormat {
    record Symbol(String name, int[] offsets) {}

    static Symbol query(Path cli, String input, int at, String rename) throws IOException, InterruptedException {
        var args = new ArrayList<>(List.of("editor", "--offset", Integer.toString(at)));
        if (rename != null) args.add("--rename=" + rename);
        String[] fields = invoke(cli, input, args).strip().split("\\t");
        if (fields.length < 3 || fields[1].isEmpty()) throw new IOException("Invalid wang editor response");
        int[] offsets = Arrays.stream(fields, 2, fields.length).mapToInt(Integer::parseInt).toArray();
        for (int p : offsets) {
            if (!input.startsWith(fields[1], p)) throw new IOException("Inconsistent Wang source offsets");
        }
        return new Symbol(fields[1], offsets);
    }

    static String run(Path cli, String input) throws IOException, InterruptedException {
        return invoke(cli, input, null);
    }

    private static String invoke(Path cli, String input, List<String> query) throws IOException, InterruptedException {
        if (!cli.isAbsolute() || !Files.isExecutable(cli)) {
            throw new IOException("WANG_CLI must be an absolute executable path.");
        }
        var dir = Files.createTempDirectory("wang-format-");
        var source = dir.resolve("buffer.wang");
        var log = dir.resolve("output.txt");
        try {
            Files.writeString(source, input);
            var command = new ArrayList<>(List.of(cli.toString()));
            command.addAll(query == null ? List.of("format", source.toString()) : query);
            var builder = new ProcessBuilder(command).directory(dir.toFile());
            if (query != null) builder.redirectInput(source.toFile());
            var process = builder.redirectErrorStream(true).redirectOutput(log.toFile()).start();
            try {
                if (!process.waitFor(10, TimeUnit.SECONDS)) throw new IOException("Wang CLI timed out");
                if (process.exitValue() != 0) throw new IOException(Files.readString(log).strip());
                return Files.readString(query == null ? source : log);
            } finally {
                if (process.isAlive()) process.destroyForcibly().waitFor();
            }
        } finally {
            Files.deleteIfExists(source);
            Files.deleteIfExists(log);
            Files.deleteIfExists(dir);
        }
    }
}
