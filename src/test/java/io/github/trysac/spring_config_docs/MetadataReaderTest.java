package io.github.trysac.spring_config_docs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import javax.tools.JavaCompiler;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests of {@link MetadataReader}. */
class MetadataReaderTest {

  private static final String SOURCE =
      """
      package demo;

      import java.time.Duration;
      import org.springframework.boot.context.properties.ConfigurationProperties;

      @ConfigurationProperties("app.mail")
      public class MailProperties {
        /** SMTP host. */
        private String host = "localhost";
        /** SMTP port. */
        private int port = 25;
        /** Connection timeout. */
        private Duration timeout;

        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        public Duration getTimeout() { return timeout; }
        public void setTimeout(Duration timeout) { this.timeout = timeout; }
      }
      """;

  private static Metadata.Property find(Metadata m, String name) {
    return m.properties().stream().filter(p -> p.name().equals(name)).findFirst().orElseThrow();
  }

  @Test
  void readsGroupsPropertiesAndHints() {
    Metadata m = MetadataReader.parse(Samples.METADATA);
    assertEquals("app.mail", m.groups().get(0).name());
    assertEquals("demo.MailProperties", m.groups().get(0).type());
    assertEquals(25, find(m, "app.mail.port").defaultValue().asInt());
    assertNull(find(m, "app.mail.host").defaultValue());
    assertEquals("Unused.", find(m, "app.mail.old").deprecation().reason());
    assertEquals("app.mail.host", find(m, "app.mail.old").deprecation().replacement());
    assertEquals(2, m.hints().get(0).values().size());
    assertEquals("HTML", m.hints().get(0).values().get(1).description());
  }

  @Test
  void emptyObjectIsEmptyMetadata() {
    Metadata m = MetadataReader.parse("{}");
    assertTrue(m.properties().isEmpty());
    assertTrue(m.groups().isEmpty());
    assertTrue(m.hints().isEmpty());
  }

  @Test
  void invalidJsonIsRejected() {
    MetadataException e =
        assertThrows(MetadataException.class, () -> MetadataReader.parse("{oops"));
    assertTrue(e.getMessage().startsWith("cannot read metadata: "));
    assertEquals("METADATA_INVALID", e.code());
    assertTrue(e.getMessage().length() < 200);
  }

  @Test
  void wrongShapesAreRejected() {
    List<String> bad =
        List.of(
            "[]",
            "",
            "{\"properties\":{}}",
            "{\"properties\":[1]}",
            "{\"properties\":[{\"type\":\"x\"}]}",
            "{\"groups\":[{\"name\":\" \"}]}",
            "{\"hints\":[{\"name\":\"a\",\"values\":[{\"description\":\"d\"}]}]}");
    for (String json : bad) {
      MetadataException e = assertThrows(MetadataException.class, () -> MetadataReader.parse(json));
      assertTrue(e.getMessage().startsWith("cannot read metadata: "), json);
    }
  }

  @Test
  void oversizedInputIsRejected() {
    String big = " ".repeat(MetadataReader.MAX_BYTES + 1);
    assertThrows(MetadataException.class, () -> MetadataReader.parse(big));
  }

  @Test
  void missingFileIsRejected(@TempDir Path dir) {
    MetadataException e =
        assertThrows(MetadataException.class, () -> MetadataReader.read(dir.resolve("none.json")));
    assertTrue(e.getMessage().startsWith("cannot read metadata: "));
  }

  @Test
  void directoryIsRejected(@TempDir Path dir) {
    assertThrows(MetadataException.class, () -> MetadataReader.read(dir));
  }

  @Test
  void readsAFile(@TempDir Path dir) throws IOException {
    Path file = dir.resolve("m.json");
    Files.writeString(file, Samples.METADATA, StandardCharsets.UTF_8);
    assertEquals(13, MetadataReader.read(file).properties().size());
  }

  @Test
  @DisplayName("real processor output is read")
  void realProcessorOutputIsRead(@TempDir Path dir) throws IOException {
    Path src = dir.resolve("src/demo/MailProperties.java");
    Files.createDirectories(src.getParent());
    Files.writeString(src, SOURCE, StandardCharsets.UTF_8);
    Path classes = Files.createDirectories(dir.resolve("classes"));
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    assertNotNull(compiler);
    String cp =
        System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
    try (StandardJavaFileManager fm =
        compiler.getStandardFileManager(null, null, StandardCharsets.UTF_8)) {
      Boolean ok =
          compiler
              .getTask(
                  null,
                  fm,
                  null,
                  List.of("-classpath", cp, "-d", classes.toString()),
                  null,
                  fm.getJavaFileObjects(src))
              .call();
      assertTrue(ok);
    }
    Path json = classes.resolve("META-INF/spring-configuration-metadata.json");
    assertTrue(Files.exists(json));
    Metadata m = MetadataReader.read(json);
    assertTrue(m.groups().stream().anyMatch(g -> g.name().equals("app.mail")));
    assertEquals("SMTP host.", find(m, "app.mail.host").description());
    assertEquals("localhost", find(m, "app.mail.host").defaultValue().asText());
    assertEquals("java.lang.Integer", find(m, "app.mail.port").type());
    assertEquals(25, find(m, "app.mail.port").defaultValue().asInt());
    assertEquals("java.time.Duration", find(m, "app.mail.timeout").type());
    String schema = JsonSchemaWriter.write(m);
    assertTrue(Pattern.compile("\"port\"").matcher(schema).find());
    assertTrue(MarkdownWriter.write(m).contains("## app.mail"));
  }
}
