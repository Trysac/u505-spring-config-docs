package io.github.trysac.spring_config_docs;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Reads {@code spring-configuration-metadata.json} files. */
public final class MetadataReader {
  /** Largest accepted metadata file, in bytes (characters for {@link #parse}). */
  public static final int MAX_BYTES = 10 * 1024 * 1024;

  private static final String PREFIX = "cannot read metadata: ";
  private static final int MAX_MESSAGE = 120;
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private MetadataReader() {}

  /**
   * Reads a metadata file.
   *
   * @param path the file
   * @return the parsed metadata
   * @throws MetadataException when the file is missing, too large or not valid metadata
   */
  public static Metadata read(Path path) {
    Objects.requireNonNull(path, "path");
    byte[] bytes;
    try {
      if (Files.size(path) > MAX_BYTES) {
        throw fail("file is larger than " + MAX_BYTES + " bytes");
      }
      bytes = Files.readAllBytes(path);
    } catch (NoSuchFileException e) {
      throw new MetadataException(PREFIX + "file not found", e);
    } catch (IOException e) {
      throw new MetadataException(PREFIX + "i/o error", e);
    }
    return parse(new String(bytes, StandardCharsets.UTF_8));
  }

  /**
   * Parses metadata from JSON text.
   *
   * @param json the JSON text
   * @return the parsed metadata
   * @throws MetadataException when the text is too large or not valid metadata
   */
  public static Metadata parse(String json) {
    Objects.requireNonNull(json, "json");
    if (json.length() > MAX_BYTES) {
      throw fail("input is larger than " + MAX_BYTES + " characters");
    }
    JsonNode root;
    try {
      root = MAPPER.readTree(json);
    } catch (JsonProcessingException e) {
      throw new MetadataException(PREFIX + abbreviate(e.getOriginalMessage()), e);
    }
    if (root == null || !root.isObject()) {
      throw fail("root is not a JSON object");
    }
    List<Metadata.Group> groups = new ArrayList<>();
    for (JsonNode n : items(root, "groups")) {
      groups.add(new Metadata.Group(name(n, "group"), text(n, "type"), text(n, "description")));
    }
    List<Metadata.Property> properties = new ArrayList<>();
    for (JsonNode n : items(root, "properties")) {
      properties.add(
          new Metadata.Property(
              name(n, "property"),
              text(n, "type"),
              text(n, "description"),
              n.get("defaultValue"),
              deprecation(n.get("deprecation"))));
    }
    List<Metadata.Hint> hints = new ArrayList<>();
    for (JsonNode n : items(root, "hints")) {
      hints.add(new Metadata.Hint(name(n, "hint"), hintValues(n)));
    }
    return new Metadata(groups, properties, hints);
  }

  private static List<Metadata.HintValue> hintValues(JsonNode hint) {
    List<Metadata.HintValue> values = new ArrayList<>();
    for (JsonNode v : items(hint, "values")) {
      JsonNode value = v.get("value");
      if (value == null) {
        throw fail("hint value without a value");
      }
      values.add(new Metadata.HintValue(value, text(v, "description")));
    }
    return values;
  }

  private static Metadata.Deprecation deprecation(JsonNode node) {
    if (node == null || !node.isObject()) {
      return null;
    }
    return new Metadata.Deprecation(
        text(node, "reason"), text(node, "replacement"), text(node, "level"));
  }

  private static List<JsonNode> items(JsonNode parent, String field) {
    JsonNode array = parent.get(field);
    if (array == null) {
      return List.of();
    }
    if (!array.isArray()) {
      throw fail(field + " is not an array");
    }
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode n : array) {
      if (!n.isObject()) {
        throw fail("an entry of " + field + " is not an object");
      }
      result.add(n);
    }
    return result;
  }

  private static String name(JsonNode node, String kind) {
    String name = text(node, "name");
    if (name == null || name.isBlank()) {
      throw fail(kind + " without a name");
    }
    return name;
  }

  private static String text(JsonNode node, String field) {
    JsonNode n = node.get(field);
    return n != null && n.isTextual() ? n.asText() : null;
  }

  private static String abbreviate(String message) {
    if (message == null) {
      return "invalid JSON";
    }
    int end = message.indexOf('\n');
    String line = end < 0 ? message : message.substring(0, end);
    return line.length() > MAX_MESSAGE ? line.substring(0, MAX_MESSAGE) : line;
  }

  private static MetadataException fail(String detail) {
    return new MetadataException(PREFIX + detail);
  }
}
