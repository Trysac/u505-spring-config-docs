package io.github.trysac.spring_config_docs;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Writes a JSON Schema (draft 2020-12) from configuration metadata. */
public final class JsonSchemaWriter {
  /** The schema dialect written in {@code $schema}. */
  public static final String DRAFT = "https://json-schema.org/draft/2020-12/schema";

  private static final int MAX_TYPE_DEPTH = 16;
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Set<String> INTEGERS =
      Set.of(
          "java.lang.Integer",
          "java.lang.Long",
          "java.lang.Short",
          "java.lang.Byte",
          "java.math.BigInteger",
          "int",
          "long",
          "short",
          "byte");
  private static final Set<String> NUMBERS =
      Set.of(
          "java.lang.Double",
          "java.lang.Float",
          "java.lang.Number",
          "java.math.BigDecimal",
          "double",
          "float");
  private static final Set<String> BOOLEANS = Set.of("java.lang.Boolean", "boolean");
  private static final Set<String> ARRAYS =
      Set.of(
          "java.util.List",
          "java.util.Set",
          "java.util.Collection",
          "java.util.SortedSet",
          "java.util.ArrayList",
          "java.util.LinkedList",
          "java.util.HashSet",
          "java.util.LinkedHashSet",
          "java.util.TreeSet");
  private static final Set<String> MAPS =
      Set.of(
          "java.util.Map",
          "java.util.HashMap",
          "java.util.LinkedHashMap",
          "java.util.TreeMap",
          "java.util.SortedMap",
          "java.util.Properties");

  private JsonSchemaWriter() {}

  /**
   * Writes the schema, nesting dotted property names into objects.
   *
   * @param metadata the metadata
   * @return the schema as pretty-printed JSON, ending with a newline
   */
  public static String write(Metadata metadata) {
    Objects.requireNonNull(metadata, "metadata");
    ObjectNode root = MAPPER.createObjectNode();
    root.put("$schema", DRAFT);
    root.put("type", "object");
    ObjectNode props = root.putObject("properties");
    Map<String, Metadata.Hint> hints = new HashMap<>();
    for (Metadata.Hint h : metadata.hints()) {
      hints.putIfAbsent(h.name(), h);
    }
    List<Metadata.Property> sorted = new ArrayList<>(metadata.properties());
    sorted.sort(Comparator.comparing(Metadata.Property::name));
    for (Metadata.Property p : sorted) {
      insert(props, p.name(), propertySchema(p, hints));
    }
    DefaultIndenter indenter = new DefaultIndenter("  ", "\n");
    DefaultPrettyPrinter printer = new DefaultPrettyPrinter();
    printer.indentObjectsWith(indenter);
    printer.indentArraysWith(indenter);
    try {
      return MAPPER.writer(printer).writeValueAsString(root) + "\n";
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("cannot serialize schema", e);
    }
  }

  private static ObjectNode propertySchema(Metadata.Property p, Map<String, Metadata.Hint> hints) {
    ObjectNode schema = typeSchema(p.type(), 0);
    applyHints(schema, p.name(), hints);
    if (p.description() != null) {
      schema.put("description", p.description());
    }
    JsonNode def = p.defaultValue();
    if (def != null && !def.isNull()) {
      schema.set("default", def.deepCopy());
    }
    if (p.deprecation() != null) {
      schema.put("deprecated", true);
    }
    return schema;
  }

  private static void applyHints(ObjectNode schema, String name, Map<String, Metadata.Hint> hints) {
    Metadata.Hint plain = hints.get(name);
    if (plain != null) {
      setEnum(valueTarget(schema), plain);
    }
    Metadata.Hint keys = hints.get(name + ".keys");
    if (keys != null && !keys.values().isEmpty()) {
      setEnum(schema.putObject("propertyNames"), keys);
    }
  }

  private static ObjectNode valueTarget(ObjectNode schema) {
    if (schema.get("items") instanceof ObjectNode items) {
      return items;
    }
    if (schema.get("additionalProperties") instanceof ObjectNode extra) {
      return extra;
    }
    return schema;
  }

  private static void setEnum(ObjectNode target, Metadata.Hint hint) {
    if (hint.values().isEmpty()) {
      return;
    }
    var values = target.putArray("enum");
    for (Metadata.HintValue v : hint.values()) {
      values.add(v.value());
    }
  }

  private static void insert(ObjectNode props, String name, ObjectNode schema) {
    List<String> parts = segments(name);
    ObjectNode current = props;
    for (int i = 0; i < parts.size() - 1; i++) {
      ObjectNode node;
      if (current.get(parts.get(i)) instanceof ObjectNode existing) {
        node = existing;
      } else {
        node = current.putObject(parts.get(i));
        node.put("type", "object");
      }
      if (node.get("properties") instanceof ObjectNode children) {
        current = children;
      } else {
        current = node.putObject("properties");
      }
    }
    String last = parts.get(parts.size() - 1);
    if (current.get(last) instanceof ObjectNode existing) {
      existing.setAll(schema);
    } else {
      current.set(last, schema);
    }
  }

  private static List<String> segments(String name) {
    List<String> parts = new ArrayList<>();
    int start = 0;
    int dot = name.indexOf('.');
    while (dot >= 0) {
      parts.add(name.substring(start, dot));
      start = dot + 1;
      dot = name.indexOf('.', start);
    }
    parts.add(name.substring(start));
    return parts;
  }

  private static ObjectNode typeSchema(String type, int depth) {
    ObjectNode s = MAPPER.createObjectNode();
    if (type == null || type.isBlank() || depth > MAX_TYPE_DEPTH) {
      return s;
    }
    String t = type.strip();
    int lt = t.indexOf('<');
    String base = lt < 0 ? t : t.substring(0, lt);
    List<String> args =
        lt >= 0 && t.endsWith(">") ? splitArgs(t.substring(lt + 1, t.length() - 1)) : List.of();
    if (base.endsWith("[]")) {
      s.put("type", "array");
      s.set("items", typeSchema(base.substring(0, base.length() - 2), depth + 1));
    } else if (INTEGERS.contains(base)) {
      s.put("type", "integer");
    } else if (NUMBERS.contains(base)) {
      s.put("type", "number");
    } else if (BOOLEANS.contains(base)) {
      s.put("type", "boolean");
    } else if (ARRAYS.contains(base)) {
      s.put("type", "array");
      s.set(
          "items", args.isEmpty() ? MAPPER.createObjectNode() : typeSchema(args.get(0), depth + 1));
    } else if (MAPS.contains(base)) {
      s.put("type", "object");
      if (args.size() > 1) {
        s.set("additionalProperties", typeSchema(args.get(1), depth + 1));
      } else {
        s.put("additionalProperties", true);
      }
    } else {
      s.put("type", "string");
    }
    return s;
  }

  private static List<String> splitArgs(String text) {
    List<String> args = new ArrayList<>();
    int level = 0;
    int start = 0;
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c == '<') {
        level++;
      } else if (c == '>') {
        level--;
      } else if (c == ',' && level == 0) {
        args.add(text.substring(start, i).strip());
        start = i + 1;
      }
    }
    args.add(text.substring(start).strip());
    return args;
  }
}
