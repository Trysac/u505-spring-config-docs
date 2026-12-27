package io.github.trysac.spring_config_docs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests of {@link Cli}, in process and as a separate process. */
class CliTest {

  private static final String DOCUMENTED_COMMAND =
      "spring-config-docs <metadata> --markdown out.md --schema out.json";
  private static final String DOCUMENTED_LAUNCHER = "java -jar";

  @Test
  void documentedLiteralsAreConsistentWithTheCli() {
    assertTrue(DOCUMENTED_COMMAND.startsWith("spring-config-docs <metadata>"));
    assertTrue(DOCUMENTED_LAUNCHER.endsWith("-jar"));
    assertTrue(run().err().contains("usage: spring-config-docs <metadata>"));
  }

  private record Result(int code, String out, String err) {}

  private static Result run(String... args) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code =
        Cli.run(
            args,
            new PrintStream(out, true, StandardCharsets.UTF_8),
            new PrintStream(err, true, StandardCharsets.UTF_8));
    return new Result(
        code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
  }

  private static Path metadata(Path dir) throws IOException {
    Path file = dir.resolve("spring-configuration-metadata.json");
    Files.writeString(file, Samples.METADATA, StandardCharsets.UTF_8);
    return file;
  }

  @Test
  void generatesBothFiles(@TempDir Path dir) throws IOException {
    Path in = metadata(dir);
    Path md = dir.resolve("out.md");
    Path js = dir.resolve("sub/out.json");
    Result r = run(in.toString(), "--markdown", md.toString(), "--schema", js.toString());
    assertEquals(0, r.code());
    assertTrue(r.out().contains("wrote "));
    Metadata m = MetadataReader.parse(Samples.METADATA);
    assertEquals(MarkdownWriter.write(m), Files.readString(md, StandardCharsets.UTF_8));
    assertEquals(JsonSchemaWriter.write(m), Files.readString(js, StandardCharsets.UTF_8));
  }

  @Test
  void checkDetectsStaleFilesAndWritesNothing(@TempDir Path dir) throws IOException {
    Path in = metadata(dir);
    Path md = dir.resolve("out.md");
    assertEquals(0, run(in.toString(), "--markdown", md.toString()).code());
    assertEquals(0, run(in.toString(), "--markdown", md.toString(), "--check").code());
    Files.writeString(md, "stale", StandardCharsets.UTF_8);
    Result r = run(in.toString(), "--markdown", md.toString(), "--check");
    assertEquals(1, r.code());
    assertTrue(r.err().contains("out.md is out of date"));
    assertEquals("stale", Files.readString(md, StandardCharsets.UTF_8));
    Path missing = dir.resolve("missing.json");
    assertEquals(1, run(in.toString(), "--schema", missing.toString(), "--check").code());
    assertFalse(Files.exists(missing));
  }

  @Test
  void missingInputExitsTwo(@TempDir Path dir) {
    Result r = run(dir.resolve("none.json").toString(), "--markdown", "out.md");
    assertEquals(2, r.code());
    assertTrue(r.err().contains("cannot read metadata: "));
  }

  @Test
  void invalidMetadataExitsTwo(@TempDir Path dir) throws IOException {
    Path in = dir.resolve("bad.json");
    Files.writeString(in, "{oops", StandardCharsets.UTF_8);
    assertEquals(2, run(in.toString(), "--markdown", "out.md").code());
  }

  @Test
  void usageErrorsExitTwo(@TempDir Path dir) throws IOException {
    Path in = metadata(dir);
    assertEquals(2, run().code());
    assertEquals(2, run("--check").code());
    assertEquals(2, run(in.toString()).code());
    assertEquals(2, run(in.toString(), "--markdown").code());
    assertEquals(2, run(in.toString(), "--bogus").code());
    assertEquals(2, run(in.toString(), in.toString(), "--markdown", "x.md").code());
    assertTrue(run().err().contains("usage: spring-config-docs"));
  }

  @Test
  void unwritableTargetExitsTwo(@TempDir Path dir) throws IOException {
    Path in = metadata(dir);
    Path blocker = dir.resolve("file");
    Files.writeString(blocker, "x", StandardCharsets.UTF_8);
    Result r = run(in.toString(), "--markdown", blocker.resolve("out.md").toString());
    assertEquals(2, r.code());
    assertTrue(r.err().contains("cannot write"));
  }

  private static Result runJar(Path jar, String... args) throws IOException, InterruptedException {
    List<String> cmd = new ArrayList<>();
    cmd.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    cmd.add("-jar");
    cmd.add(jar.toString());
    cmd.addAll(List.of(args));
    Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
    String output = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    assertTrue(p.waitFor(120, TimeUnit.SECONDS));
    return new Result(p.exitValue(), output, output);
  }

  private static Path launcherJar(Path dir) throws IOException {
    String prop = System.getProperty("cli.jar");
    if (prop != null && Files.isRegularFile(Path.of(prop))) {
      return Path.of(prop);
    }
    Path target = Path.of("target");
    if (Files.isDirectory(target)) {
      try (var s = Files.list(target)) {
        Path packaged =
            s.filter(
                    p -> {
                      String n = p.getFileName().toString();
                      return n.startsWith("spring-config-docs")
                          && n.endsWith(".jar")
                          && !n.contains("sources")
                          && !n.contains("javadoc");
                    })
                .findFirst()
                .orElse(null);
        if (packaged != null) {
          return packaged;
        }
      }
    }
    String cp =
        System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
    List<String> entries = new ArrayList<>();
    int start = 0;
    while (start <= cp.length()) {
      int idx = cp.indexOf(File.pathSeparator, start);
      int end = idx < 0 ? cp.length() : idx;
      String entry = cp.substring(start, end);
      if (!entry.isEmpty()) {
        entries.add(Path.of(entry).toAbsolutePath().toUri().toString());
      }
      start = end + File.pathSeparator.length();
    }
    Manifest manifest = new Manifest();
    Attributes attrs = manifest.getMainAttributes();
    attrs.put(Attributes.Name.MANIFEST_VERSION, "1.0");
    attrs.put(Attributes.Name.MAIN_CLASS, Cli.class.getName());
    attrs.put(Attributes.Name.CLASS_PATH, String.join(" ", entries));
    Path jar = dir.resolve("spring-config-docs.jar");
    try (OutputStream os = Files.newOutputStream(jar);
        JarOutputStream jos = new JarOutputStream(os, manifest)) {
      jos.flush();
    }
    return jar;
  }

  @Test
  void documentedCommandLineWorksViaJavaJar(@TempDir Path dir)
      throws IOException, InterruptedException {
    Path in = metadata(dir);
    Path md = dir.resolve("out.md");
    Path js = dir.resolve("out.json");
    Result r =
        runJar(
            launcherJar(dir),
            in.toString(),
            "--markdown",
            md.toString(),
            "--schema",
            js.toString());
    assertEquals(0, r.code(), r.out());
    assertTrue(Files.exists(md) && Files.exists(js));
  }

  @Test
  void jarRunsAsASeparateProcess(@TempDir Path dir) throws IOException, InterruptedException {
    Path jar = launcherJar(dir);
    Path in = metadata(dir);
    Path md = dir.resolve("out.md");
    Path js = dir.resolve("out.json");
    Result r = runJar(jar, in.toString(), "--markdown", md.toString(), "--schema", js.toString());
    assertEquals(0, r.code(), r.out());
    Metadata m = MetadataReader.parse(Samples.METADATA);
    assertEquals(MarkdownWriter.write(m), Files.readString(md, StandardCharsets.UTF_8));
    assertEquals(JsonSchemaWriter.write(m), Files.readString(js, StandardCharsets.UTF_8));
    Files.writeString(md, "stale", StandardCharsets.UTF_8);
    Result check = runJar(jar, in.toString(), "--markdown", md.toString(), "--check");
    assertEquals(1, check.code());
    assertTrue(check.out().contains("out.md is out of date"));
    Result missing = runJar(jar, dir.resolve("none.json").toString(), "--markdown", "x.md");
    assertEquals(2, missing.code());
  }
}
