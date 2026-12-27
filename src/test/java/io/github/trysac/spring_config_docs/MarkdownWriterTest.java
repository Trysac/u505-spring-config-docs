package io.github.trysac.spring_config_docs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of {@link MarkdownWriter}. */
class MarkdownWriterTest {

  private static final String MD = MarkdownWriter.write(MetadataReader.parse(Samples.METADATA));

  @Test
  void oneSectionPerGroupWithHeader() {
    assertTrue(MD.contains("## app.mail\n"));
    assertTrue(MD.contains("## other.group\n"));
    assertTrue(MD.contains("## (root)\n"));
    assertTrue(MD.contains("| Property | Type | Default | Description |"));
    assertEquals(3, MD.split("\\| Property \\| Type ", -1).length - 1);
  }

  @Test
  void missingDefaultIsAnEmptyCellAndPipeIsEscaped() {
    assertTrue(MD.contains("| `app.mail.host` | `java.lang.String` |  | Host. |"));
    assertTrue(MD.contains("Port \\| number."));
    assertTrue(MD.contains("| `25` |"));
    assertTrue(MD.contains("| `5s` |"));
  }

  @Test
  void propertiesAreSortedByName() {
    int attrs = MD.indexOf("`app.mail.attrs`");
    int host = MD.indexOf("`app.mail.host`");
    int port = MD.indexOf("`app.mail.port`");
    assertTrue(attrs < host && host < port);
  }

  @Test
  void deprecatedPropertyShowsReasonAndReplacement() {
    assertTrue(MD.contains("**Deprecated**: Unused. Use `app.mail.host` instead."));
  }

  @Test
  void deprecationWithoutDetailsAndNonTextDefaults() {
    Metadata m =
        MetadataReader.parse(
            "{\"properties\":[{\"name\":\"a.b\",\"description\":\"D\",\"defaultValue\":[1,2],"
                + "\"deprecation\":{}},{\"name\":\"a.c\",\"deprecation\":{},"
                + "\"defaultValue\":null,\"description\":\"x\\ny\"}]}");
    String md = MarkdownWriter.write(m);
    assertTrue(md.contains("`[1,2]`"));
    assertTrue(md.contains("D **Deprecated**"));
    assertTrue(md.contains("| x y **Deprecated** |"));
  }

  @Test
  void emptyMetadataHasOnlyTheTitle() {
    assertEquals(
        "# Configuration properties\n",
        MarkdownWriter.write(new Metadata(List.of(), List.of(), List.of())));
  }

  @Test
  void longestGroupWins() {
    Metadata m =
        MetadataReader.parse(
            "{\"groups\":[{\"name\":\"a\"},{\"name\":\"a.b\"}],"
                + "\"properties\":[{\"name\":\"a.b.c\"}]}");
    assertTrue(MarkdownWriter.write(m).contains("## a.b\n"));
  }
}
