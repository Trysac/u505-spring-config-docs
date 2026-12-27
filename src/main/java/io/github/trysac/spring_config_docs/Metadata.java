package io.github.trysac.spring_config_docs;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Immutable view of a {@code spring-configuration-metadata.json} file.
 *
 * @param groups the property groups
 * @param properties the properties
 * @param hints the value hints
 */
public record Metadata(List<Group> groups, List<Property> properties, List<Hint> hints) {

  /** Copies the lists so the record is immutable. */
  public Metadata {
    groups = List.copyOf(groups);
    properties = List.copyOf(properties);
    hints = List.copyOf(hints);
  }

  /**
   * A group of properties, usually one {@code @ConfigurationProperties} class.
   *
   * @param name the group name, such as {@code app.mail}
   * @param type the class name, or null
   * @param description the description, or null
   */
  public record Group(String name, String type, String description) {}

  /**
   * A configuration property.
   *
   * @param name the full property name
   * @param type the Java type, or null
   * @param description the description, or null
   * @param defaultValue the default value as JSON, or null when there is none
   * @param deprecation the deprecation data, or null when not deprecated
   */
  public record Property(
      String name,
      String type,
      String description,
      JsonNode defaultValue,
      Deprecation deprecation) {}

  /**
   * Deprecation data of a property.
   *
   * @param reason the reason, or null
   * @param replacement the replacement property, or null
   * @param level the level such as {@code warning}, or null
   */
  public record Deprecation(String reason, String replacement, String level) {}

  /**
   * Value hints of a property.
   *
   * @param name the property name (optionally suffixed with {@code .keys})
   * @param values the suggested values
   */
  public record Hint(String name, List<HintValue> values) {

    /** Copies the list so the record is immutable. */
    public Hint {
      values = List.copyOf(values);
    }
  }

  /**
   * One suggested value.
   *
   * @param value the value as JSON
   * @param description the description, or null
   */
  public record HintValue(JsonNode value, String description) {}
}
