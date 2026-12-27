package io.github.trysac.spring_config_docs;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Writes a Markdown reference page from configuration metadata. */
public final class MarkdownWriter {
  private static final String ROOT_GROUP = "(root)";

  private MarkdownWriter() {}

  /**
   * Writes one section per group, with its properties sorted by name.
   *
   * @param metadata the metadata
   * @return the Markdown text, ending with a newline
   */
  public static String write(Metadata metadata) {
    Objects.requireNonNull(metadata, "metadata");
    Map<String, List<Metadata.Property>> byGroup = new TreeMap<>();
    for (Metadata.Property p : metadata.properties()) {
      byGroup.computeIfAbsent(groupOf(p.name(), metadata), k -> new ArrayList<>()).add(p);
    }
    StringBuilder sb = new StringBuilder("# Configuration properties\n");
    for (Map.Entry<String, List<Metadata.Property>> e : byGroup.entrySet()) {
      sb.append("\n## ").append(e.getKey()).append("\n\n");
      sb.append("| Property | Type | Default | Description |\n");
      sb.append("| --- | --- | --- | --- |\n");
      List<Metadata.Property> rows = e.getValue();
      rows.sort(Comparator.comparing(Metadata.Property::name));
      for (Metadata.Property p : rows) {
        sb.append(row(p));
      }
    }
    return sb.toString();
  }

  private static String row(Metadata.Property p) {
    String type = p.type() == null || p.type().isEmpty() ? "" : "`" + escape(p.type()) + "`";
    String def = defaultText(p.defaultValue());
    String defCell = def.isEmpty() ? "" : "`" + escape(def) + "`";
    return "| `"
        + escape(p.name())
        + "` | "
        + type
        + " | "
        + defCell
        + " | "
        + description(p)
        + " |\n";
  }

  private static String description(Metadata.Property p) {
    StringBuilder sb = new StringBuilder();
    if (p.description() != null) {
      sb.append(escape(p.description()));
    }
    Metadata.Deprecation d = p.deprecation();
    if (d != null) {
      if (sb.length() > 0) {
        sb.append(' ');
      }
      sb.append("**Deprecated**");
      if (d.reason() != null) {
        sb.append(": ").append(escape(d.reason()));
      }
      if (d.replacement() != null) {
        sb.append(" Use `").append(escape(d.replacement())).append("` instead.");
      }
    }
    return sb.toString();
  }

  private static String defaultText(JsonNode node) {
    if (node == null || node.isNull()) {
      return "";
    }
    return node.isTextual() ? node.asText() : node.toString();
  }

  private static String groupOf(String name, Metadata metadata) {
    String best = null;
    for (Metadata.Group g : metadata.groups()) {
      String prefix = g.name() + ".";
      if (name.startsWith(prefix) && (best == null || g.name().length() > best.length())) {
        best = g.name();
      }
    }
    if (best != null) {
      return best;
    }
    int dot = name.lastIndexOf('.');
    return dot < 0 ? ROOT_GROUP : name.substring(0, dot);
  }

  private static String escape(String s) {
    return s.replace("|", "\\|").replace("\r", " ").replace("\n", " ");
  }
}
