package io.github.trysac.spring_config_docs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

/** Tests of {@link JsonSchemaWriter}. */
class JsonSchemaWriterTest {

  private static JsonNode schema(String metadataJson) throws JsonProcessingException {
    return new ObjectMapper().readTree(JsonSchemaWriter.write(MetadataReader.parse(metadataJson)));
  }

  private static JsonNode mail() throws JsonProcessingException {
    return schema(Samples.METADATA).at("/properties/app/properties/mail/properties");
  }

  @Test
  void headerAndNesting() throws JsonProcessingException {
    JsonNode root = schema(Samples.METADATA);
    assertEquals("https://json-schema.org/draft/2020-12/schema", root.get("$schema").asText());
    assertEquals("object", root.at("/properties/app/properties/mail/type").asText());
    assertEquals("integer", mail().at("/port/type").asText());
    assertEquals(25, mail().at("/port/default").asInt());
    assertEquals("Port | number.", mail().at("/port/description").asText());
  }

  @Test
  void typesAreMapped() throws JsonProcessingException {
    assertEquals("string", mail().at("/timeout/type").asText());
    assertEquals("array", mail().at("/to/type").asText());
    assertEquals("string", mail().at("/to/items/type").asText());
    assertEquals("number", mail().at("/ratio/type").asText());
    assertEquals("boolean", mail().at("/enabled/type").asText());
    assertEquals("integer", mail().at("/ids/items/type").asText());
    assertEquals("string", schema(Samples.METADATA).at("/properties/top/type").asText());
    assertTrue(
        schema(Samples.METADATA)
            .at("/properties/other/properties/group/properties/value")
            .isObject());
  }

  @Test
  void hintsBecomeEnums() throws JsonProcessingException {
    JsonNode mode = mail().get("mode");
    assertEquals("plain", mode.at("/enum/0").asText());
    assertEquals("html", mode.at("/enum/1").asText());
    assertEquals("a", mail().at("/to/items/enum/0").asText());
    assertEquals("v", mail().at("/headers/additionalProperties/enum/0").asText());
    assertEquals("k", mail().at("/headers/propertyNames/enum/0").asText());
  }

  @Test
  void mapsBecomeObjectsWithAdditionalProperties() throws JsonProcessingException {
    assertEquals("object", mail().at("/headers/type").asText());
    assertEquals("string", mail().at("/headers/additionalProperties/type").asText());
    assertTrue(mail().at("/attrs/additionalProperties").asBoolean());
  }

  @Test
  void deprecatedIsMarked() throws JsonProcessingException {
    assertTrue(mail().at("/old/deprecated").asBoolean());
  }

  @Test
  void leafAndParentOfTheSameNameMerge() throws JsonProcessingException {
    JsonNode root =
        schema(
            "{\"properties\":[{\"name\":\"a.b.c\",\"type\":\"java.lang.String\"},"
                + "{\"name\":\"a.b\",\"type\":\"java.util.Map<java.lang.String,"
                + "java.util.List<java.lang.Integer>>\"}]}");
    JsonNode b = root.at("/properties/a/properties/b");
    assertEquals("object", b.get("type").asText());
    assertEquals("string", b.at("/properties/c/type").asText());
    assertEquals("array", b.at("/additionalProperties/type").asText());
    assertEquals("integer", b.at("/additionalProperties/items/type").asText());
  }

  @Test
  void missingTypeGivesAnyValueSchema() throws JsonProcessingException {
    JsonNode p =
        schema("{\"properties\":[{\"name\":\"x\"},{\"name\":\"y\",\"type\":\"java.util.List\"}]}")
            .get("properties");
    assertTrue(p.get("x").isEmpty());
    assertTrue(p.at("/y/items").isEmpty());
  }

  @Test
  void deeplyNestedGenericsDoNotRecurseForever() throws JsonProcessingException {
    String type = "java.util.List<".repeat(40) + "java.lang.String" + ">".repeat(40);
    JsonNode p = schema("{\"properties\":[{\"name\":\"x\",\"type\":\"" + type + "\"}]}");
    assertEquals("array", p.at("/properties/x/type").asText());
  }
}
