package io.github.trysac.spring_config_docs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.jqwik.api.Assume;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.StringLength;

/** Property tests of the writers. */
class MarkdownPropertiesTest {

  @Property
  void pipesAreAlwaysEscaped(@ForAll @StringLength(max = 40) String description) {
    Assume.that(description.indexOf('\\') < 0);
    Metadata m =
        new Metadata(
            List.of(),
            List.of(new Metadata.Property("app.x", "java.lang.String", description, null, null)),
            List.of());
    String md = MarkdownWriter.write(m);
    String row = md.substring(md.indexOf("| `app.x`"));
    int pipes = 0;
    for (int i = 0; i < row.length(); i++) {
      if (row.charAt(i) == '|' && (i == 0 || row.charAt(i - 1) != '\\')) {
        pipes++;
      }
    }
    assertEquals(5, pipes);
  }

  @Property
  void schemaIsDeterministic(@ForAll @StringLength(max = 20) String description) {
    Metadata m =
        new Metadata(
            List.of(),
            List.of(new Metadata.Property("a.b.c", "java.lang.Integer", description, null, null)),
            List.of());
    assertEquals(JsonSchemaWriter.write(m), JsonSchemaWriter.write(m));
  }
}
