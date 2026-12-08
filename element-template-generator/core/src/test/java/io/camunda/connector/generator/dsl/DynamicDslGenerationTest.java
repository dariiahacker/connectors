/*
 * Copyright Camunda Services GmbH and/or licensed to Camunda Services GmbH
 * under one or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information regarding copyright
 * ownership. Camunda licenses this file to you under the Apache License,
 * Version 2.0; you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.camunda.connector.generator.dsl;

import static io.camunda.connector.generator.java.annotation.BpmnType.SERVICE_TASK;
import static io.camunda.connector.generator.java.annotation.BpmnType.TASK;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.camunda.connector.generator.dsl.DropdownProperty.DropdownChoice;
import io.camunda.connector.generator.dsl.PropertyBinding.ZeebeInput;
import io.camunda.connector.generator.dsl.PropertyBinding.ZeebeTaskHeader;
import io.camunda.connector.generator.java.annotation.FeelMode;
import io.camunda.connector.generator.java.json.ElementTemplateModule;
import io.camunda.connector.validator.rule.SchemaRule;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;

/** Runtime assembly spike */
class DynamicDslGenerationTest {

  private final ObjectMapper mapper =
      new ObjectMapper().registerModule(new ElementTemplateModule());
  private final SchemaRule schemaRule = new SchemaRule();

  @Test
  void usesRequestMetadataWithoutAnnotatedConnectorClasses() throws Exception {
    var request = approvalRequest();
    JsonNode json = generate(request, 42L, "example:runtime", "3");

    assertThat(json.path("id").asText()).isEqualTo(request.path("id").asText());
    assertThat(json.path("name").asText()).isEqualTo(request.path("name").asText());
    assertThat(json.path("description").asText()).isEqualTo(request.path("description").asText());
    assertThat(json.path("version").asLong()).isEqualTo(42L);
    // This supported target only makes the assembly spike buildable. It is not a User Task.
    assertThat(json.at("/elementType/value").asText()).isEqualTo("bpmn:ServiceTask");
    assertThat(json.path("appliesTo")).isEqualTo(mapper.readTree("[\"bpmn:Task\"]"));
    assertConformsToCamundaSchema(json);
  }

  @Test
  void mapsRuntimeFieldCollectionsToTypesBindingsAndGroups() throws Exception {
    JsonNode json = generate(approvalRequest(), 42L, "example:runtime", "3");

    assertThat(ids(json, "groups"))
        .containsExactly("tasktype", "metadata", "completion", "task", "connector", "output");
    assertThat(ids(json, "properties"))
        .containsExactly(
            "TaskTypeMode",
            "TaskTypeName",
            "TaskTypeSchema",
            "TaskTypeMetadataSchema",
            "metadata.customerId",
            "metadata.tags",
            "metadata.attempts",
            "completion.approved",
            "TaskMetadata",
            "TaskData",
            "runtimeId",
            "runtimeVersion",
            "resultVariable",
            "resultExpression",
            "");
    assertThat(property(json, "metadata.customerId").path("type").asText()).isEqualTo("String");
    assertThat(property(json, "metadata.tags").path("type").asText()).isEqualTo("Text");
    assertThat(property(json, "metadata.tags").path("feel").asText()).isEqualTo("required");
    assertThat(property(json, "metadata.attempts").path("type").asText()).isEqualTo("Number");
    assertThat(property(json, "completion.approved").path("type").asText()).isEqualTo("Boolean");
    assertThat(property(json, "metadata.customerId").path("group").asText()).isEqualTo("metadata");
    assertThat(property(json, "completion.approved").at("/binding/name").asText())
        .isEqualTo("completion.approved");
    assertThat(property(json, "completion.approved").at("/binding/type").asText())
        .isEqualTo("zeebe:input");
  }

  @Test
  void applicationMappingControlsMetadataAndCompletionRequiredness() throws Exception {
    JsonNode json = generate(approvalRequest(), 42L, "example:runtime", "3");

    assertThat(property(json, "metadata.customerId").path("optional").asBoolean()).isFalse();
    assertThat(property(json, "metadata.customerId").at("/constraints/notEmpty").asBoolean())
        .isTrue();
    assertThat(property(json, "metadata.tags").path("optional").asBoolean()).isTrue();
    // Completion prefill remains optional even though the source schema requires approved.
    assertThat(property(json, "completion.approved").path("optional").asBoolean()).isTrue();
    assertThat(property(json, "completion.approved").has("constraints")).isFalse();
  }

  @Test
  void preservesRuntimeSchemaValuesDropdownChoicesAndConditions() throws Exception {
    var request = approvalRequest();
    JsonNode json = generate(request, 42L, "example:runtime", "3");

    assertThat(property(json, "TaskTypeName").path("value").asText())
        .isEqualTo(request.path("name").asText());
    assertThat(property(json, "TaskTypeName").path("condition"))
        .isEqualTo(
            mapper.readTree(
                """
                {"property":"TaskTypeMode","equals":"integrated","type":"simple"}
                """));
    assertThat(property(json, "TaskTypeMode").path("choices")).isEqualTo(request.path("modes"));
    assertThat(property(json, "TaskTypeSchema").path("value").asText())
        .isEqualTo("=" + request.path("schemaCompletionData"));
    assertThat(property(json, "TaskTypeMetadataSchema").path("value").asText())
        .isEqualTo("=" + request.path("schemaExtendedData"));
  }

  @Test
  void preservesCallerSuppliedFeelAndIndependentConnectorHeaders() throws Exception {
    var request = approvalRequest();
    JsonNode json = generate(request, 42L, "example:runtime", "3");

    assertThat(property(json, "TaskMetadata").path("value").asText())
        .isEqualTo(request.path("metadataExpression").asText());
    assertThat(property(json, "TaskData").path("value").asText())
        .isEqualTo(request.path("completionExpression").asText());
    assertThat(property(json, "TaskMetadata").path("feel").asText()).isEqualTo("required");
    assertThat(property(json, "runtimeId").at("/binding/key").asText())
        .isEqualTo("elementTemplateId");
    assertThat(property(json, "runtimeId").path("value").asText()).isEqualTo("example:runtime");
    assertThat(property(json, "runtimeVersion").path("value").asText()).isEqualTo("3");
    assertThat(property(json, "runtimeVersion").path("type").asText()).isEqualTo("Hidden");
    assertThat(property(json, "resultExpression").at("/binding/key").asText())
        .isEqualTo("resultExpression");
  }

  @Test
  void differentRequestsProduceDifferentPropertySetsWithoutLeakingState() throws Exception {
    var firstRequest = approvalRequest();
    var secondRequest =
        mapper.readTree(
            """
            {
              "id":"order-review", "name":"Order review", "description":"Review an order",
              "modes":[{"name":"Embedded definition","value":"integrated"}],
              "schemaExtendedData":{"type":"object","properties":{"orderId":{"type":"string"}}},
              "schemaCompletionData":{"type":"object","properties":{}},
              "metadataExpression":"={\\\"orderId\\\": metadata.orderId}",
              "completionExpression":"={}"
            }
            """);
    JsonNode first = generate(firstRequest, 42L, "example:first", "3");
    JsonNode second = generate(secondRequest, 43L, "example:second", "4");

    assertThat(second.path("id").asText()).isEqualTo("order-review");
    assertThat(second.path("name").asText()).isEqualTo("Order review");
    assertThat(second.path("version").asLong()).isEqualTo(43L);
    assertThat(ids(second, "properties"))
        .contains("metadata.orderId")
        .doesNotContain("metadata.customerId", "metadata.tags", "completion.approved");
    assertThat(second.path("properties").size()).isEqualTo(first.path("properties").size() - 3);
    assertThat(property(second, "TaskTypeMode").path("choices"))
        .isEqualTo(secondRequest.path("modes"));
    assertThat(property(second, "runtimeId").path("value").asText()).isEqualTo("example:second");
    assertThat(generate(firstRequest, 42L, "example:first", "3")).isEqualTo(first);
    assertConformsToCamundaSchema(first);
    assertConformsToCamundaSchema(second);
  }

  private JsonNode generate(
      JsonNode request, long version, String runtimeId, String runtimeVersion) {
    var choices = new ArrayList<DropdownChoice>();
    request
        .path("modes")
        .forEach(mode ->
            choices.add(
                new DropdownChoice(mode.path("name").asText(), mode.path("value").asText())));
    var integrated = new PropertyCondition.Equals("TaskTypeMode", "integrated");
    List<PropertyGroup> groups =
        List.of(
            PropertyGroup.builder()
                .id("tasktype")
                .label("Task Type Definition")
                .properties(
                    DropdownProperty.builder()
                        .choices(choices)
                        .id("TaskTypeMode")
                        .label("Mode")
                        .value("integrated")
                        .optional(false)
                        .binding(new ZeebeInput("TaskTypeMode")),
                    StringProperty.builder()
                        .id("TaskTypeName")
                        .label("Name")
                        .value(request.path("name").asText())
                        .condition(integrated)
                        .binding(new ZeebeInput("TaskTypeName")),
                    TextProperty.builder()
                        .id("TaskTypeSchema")
                        .label("Completion schema")
                        .value("=" + request.path("schemaCompletionData"))
                        .feel(FeelMode.required)
                        .condition(integrated)
                        .binding(new ZeebeInput("TaskTypeSchema")),
                    TextProperty.builder()
                        .id("TaskTypeMetadataSchema")
                        .label("Metadata schema")
                        .value("=" + request.path("schemaExtendedData"))
                        .feel(FeelMode.required)
                        .condition(integrated)
                        .binding(new ZeebeInput("TaskTypeMetadataSchema")))
                .build(),
            PropertyGroup.builder()
                .id("metadata")
                .label("Metadata")
                .properties(flatInputs(request.path("schemaExtendedData"), "metadata", true))
                .build(),
            PropertyGroup.builder()
                .id("completion")
                .label("Completion")
                .properties(flatInputs(request.path("schemaCompletionData"), "completion", false))
                .build(),
            PropertyGroup.builder()
                .id("task")
                .label("Task Definition")
                .properties(
                    TextProperty.builder()
                        .id("TaskMetadata")
                        .label("Metadata")
                        .value(request.path("metadataExpression").asText())
                        .feel(FeelMode.required)
                        .binding(new ZeebeInput("TaskMetadata")),
                    TextProperty.builder()
                        .id("TaskData")
                        .label("Completion data")
                        .value(request.path("completionExpression").asText())
                        .feel(FeelMode.required)
                        .binding(new ZeebeInput("TaskData")))
                .build(),
            PropertyGroup.builder().id("connector").label("Connector").build(),
            PropertyGroup.outputGroupOutbound(null, null, null));

    var template =
        ElementTemplateBuilder.createOutbound()
            .id(request.path("id").asText())
            .name(request.path("name").asText())
            .description(request.path("description").asText())
            .version(version)
            // Required by this branch's outbound builder; not the supplied User Task's execution
            // type.
            .type("example:dynamic-assembly")
            .appliesTo(TASK)
            .elementType(SERVICE_TASK)
            .propertyGroups(groups)
            .properties(
                List.of(
                    HiddenProperty.builder()
                        .id("runtimeId")
                        .group("connector")
                        .value(runtimeId)
                        .binding(new ZeebeTaskHeader("elementTemplateId"))
                        .build(),
                    HiddenProperty.builder()
                        .id("runtimeVersion")
                        .group("connector")
                        .value(runtimeVersion)
                        .binding(new ZeebeTaskHeader("elementTemplateVersion"))
                        .build()))
            .reorderPropertiesByGroup(
                List.of("tasktype", "metadata", "completion", "task", "connector", "output"))
            .build();
    return mapper.valueToTree(template);
  }

  /**
   * Illustrative application-owned mapping: direct fields only, no recursion or schema evaluation.
   */
  private List<Property> flatInputs(JsonNode schema, String group, boolean enforceRequired) {
    List<Property> properties = new ArrayList<>();
    schema
        .path("properties")
        .properties()
        .forEach(field -> {
          String id = group + "." + field.getKey();
          PropertyBuilder builder =
              switch (field.getValue().path("type").asText()) {
                case "string" -> StringProperty.builder().feel(FeelMode.optional);
                case "integer", "number" -> NumberProperty.builder().feel(FeelMode.optional);
                case "boolean" -> BooleanProperty.builder().feel(FeelMode.optional);
                default -> TextProperty.builder().feel(FeelMode.required);
              };
          boolean required =
              enforceRequired
                  && StreamSupport.stream(schema.path("required").spliterator(), false)
                      .anyMatch(n -> n.asText().equals(field.getKey()));
          if (required) {
            builder.constraints(PropertyConstraints.builder().notEmpty(true).build());
          }
          properties.add(
              builder
                  .id(id)
                  .label(field.getKey())
                  .group(group)
                  .optional(!required)
                  .binding(new ZeebeInput(id))
                  .build());
        });
    return properties;
  }

  private JsonNode approvalRequest() throws Exception {
    return mapper.readTree(
        """
        {
          "id":"customer-approval", "name":"Customer approval", "description":"Approve a request",
          "modes":[{"name":"Integrated","value":"integrated"},{"name":"Id","value":"id"}],
          "schemaExtendedData":{
            "type":"object",
            "properties":{
              "customerId":{"type":"string"},
              "tags":{"type":"array","items":{"type":"string"}},
              "attempts":{"type":"integer"}
            },
            "required":["customerId"]
          },
          "schemaCompletionData":{
            "type":"object", "properties":{"approved":{"type":"boolean"}}, "required":["approved"]
          },
          "metadataExpression":"={\\\"customerId\\\": metadata.customerId, \\\"tags\\\": metadata.tags, \\\"attempts\\\": metadata.attempts}",
          "completionExpression":"={\\\"approved\\\": completion.approved}"
        }
        """);
  }

  private static List<String> ids(JsonNode template, String array) {
    return StreamSupport.stream(template.path(array).spliterator(), false)
        .map(node -> node.path("id").asText())
        .toList();
  }

  private static JsonNode property(JsonNode template, String id) {
    return StreamSupport.stream(template.path("properties").spliterator(), false)
        .filter(node -> id.equals(node.path("id").asText()))
        .findFirst()
        .orElseThrow();
  }

  private void assertConformsToCamundaSchema(JsonNode template) {
    var findings = schemaRule.apply(Path.of("dynamic-template.json"), template);
    assertThat(findings).isEmpty();
  }
}
