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
package io.camunda.connector.generator.java;

import static io.camunda.connector.generator.java.annotation.BpmnType.*;
import static io.camunda.connector.generator.java.annotation.TemplateProperty.BindingType.*;
import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.camunda.connector.generator.dsl.ElementTemplateBuilder;
import io.camunda.connector.generator.dsl.HiddenProperty;
import io.camunda.connector.generator.dsl.Property;
import io.camunda.connector.generator.dsl.PropertyBinding.*;
import io.camunda.connector.generator.dsl.PropertyGroup;
import io.camunda.connector.generator.java.annotation.ElementTemplate;
import io.camunda.connector.generator.java.annotation.FeelMode;
import io.camunda.connector.generator.java.annotation.TemplateProperty;
import io.camunda.connector.generator.java.json.ElementTemplateModule;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class UserTaskTemplateTest {
  private static final long VERSION = 1782901864691L;
  private final ClassBasedTemplateGenerator generator = new ClassBasedTemplateGenerator();
  private final ObjectMapper mapper =
      new ObjectMapper().registerModule(new ElementTemplateModule());

  @ElementTemplate(
      id = "example.user-task",
      name = "User Task Connector",
      version = VERSION,
      entriesVisible = ElementTemplate.EntriesVisible.FALSE,
      documentationRef = "https://docs.camunda.io/docs/8.10/components/modeler/element-templates/",
      description =
          "Example user task template with integrated task type definitions or references to existing task types by ID.",
      inputDataClass = {
        UserTaskInput.class,
        ManagedVersion.class,
        Headers.class,
        ManagedExecution.class,
        Output.class
      },
      elementTypes =
          @ElementTemplate.ConnectorElementType(appliesTo = TASK, elementType = USER_TASK),
      propertyGroups = {
        @ElementTemplate.PropertyGroup(id = "tasktype", label = "Task Type Definition"),
        @ElementTemplate.PropertyGroup(id = "task", label = "Task Definition"),
        @ElementTemplate.PropertyGroup(id = "connector", label = "Connector"),
        @ElementTemplate.PropertyGroup(id = "output", label = "Output")
      })
  static class ManagedUserTask {}

  @ElementTemplate(
      id = "example.user-task",
      name = "Legacy User Task",
      version = 1756883137696L,
      entriesVisible = ElementTemplate.EntriesVisible.FALSE,
      inputDataClass = {UserTaskInput.class, LegacyVersion.class, Headers.class, Output.class},
      elementTypes =
          @ElementTemplate.ConnectorElementType(appliesTo = TASK, elementType = USER_TASK),
      propertyGroups = {
        @ElementTemplate.PropertyGroup(id = "tasktype", label = "Task Type Definition"),
        @ElementTemplate.PropertyGroup(id = "task", label = "Task Definition"),
        @ElementTemplate.PropertyGroup(id = "connector", label = "Connector"),
        @ElementTemplate.PropertyGroup(id = "output", label = "Output")
      })
  static class LegacyUserTask {}

  record UserTaskInput(
      @TemplateProperty(
              label = "Mode",
              description = "Choose how you want to specify your TaskType.",
              group = "tasktype",
              type = TemplateProperty.PropertyType.Dropdown,
              defaultValue = "integrated",
              choices = {
                @TemplateProperty.DropdownPropertyChoice(
                    label = "Integrated",
                    value = "integrated"),
                @TemplateProperty.DropdownPropertyChoice(label = "Id", value = "id")
              })
          String TaskTypeMode,
      @TemplateProperty(
              label = "Id",
              description = "UUID of a TaskType. Must be available.",
              group = "tasktype",
              constraints =
                  @TemplateProperty.PropertyConstraints(
                      notEmpty = true,
                      pattern =
                          @TemplateProperty.Pattern(
                              value =
                                  "^([0-9a-fA-F]{8}\\-[0-9a-fA-F]{4}\\-[0-9a-fA-F]{4}\\-[0-9a-fA-F]{4}\\-[0-9a-fA-F]{12})",
                              message = "Must be a UUID")),
              condition =
                  @TemplateProperty.PropertyCondition(property = "TaskTypeMode", equals = "id"))
          String TaskTypeId,
      @TemplateProperty(
              label = "Name",
              description = "Name for all Tasks of this TaskType",
              group = "tasktype",
              constraints = @TemplateProperty.PropertyConstraints(notEmpty = true),
              condition =
                  @TemplateProperty.PropertyCondition(
                      property = "TaskTypeMode",
                      equals = "integrated"))
          String TaskTypeName,
      @TemplateProperty(
              label = "Description",
              description = "Description for all Tasks of this TaskType",
              group = "tasktype",
              constraints = @TemplateProperty.PropertyConstraints(notEmpty = true),
              condition =
                  @TemplateProperty.PropertyCondition(
                      property = "TaskTypeMode",
                      equals = "integrated"))
          String TaskTypeDescription,
      @TemplateProperty(
              label = "Schema",
              description =
                  "JSON Schema for the Data of all Tasks of this TaskType. To be entered by the user to complete a Task.",
              constraints = @TemplateProperty.PropertyConstraints(notEmpty = true),
              group = "tasktype",
              type = TemplateProperty.PropertyType.Text,
              feel = FeelMode.required,
              defaultValue =
                  "={\n\t\"$schema\": \"http://json-schema.org/draft-07/schema#\",\n    \"type\": \"object\",\n    \"properties\": {\n        \"aTextValue\": {\n            \"type\": \"string\"\n        }\n    },\n    \"required\": [\"aTextValue\"]\n}",
              condition =
                  @TemplateProperty.PropertyCondition(
                      property = "TaskTypeMode",
                      equals = "integrated"))
          String TaskTypeSchema,
      @TemplateProperty(
              label = "UI Schema",
              description = "JSON UI Schema for Metadata of all Tasks of this TaskType",
              group = "tasktype",
              type = TemplateProperty.PropertyType.Text,
              optional = true,
              condition =
                  @TemplateProperty.PropertyCondition(
                      property = "TaskTypeMode",
                      equals = "integrated"))
          String TaskTypeUiSchema,
      @TemplateProperty(
              label = "Metadata Schema",
              description =
                  "JSON Schema for Metadata (ExtendedData) of all Tasks of this TaskType. Should be used to filter/group/search Tasks in the UI.",
              constraints = @TemplateProperty.PropertyConstraints(notEmpty = true),
              group = "tasktype",
              type = TemplateProperty.PropertyType.Text,
              feel = FeelMode.required,
              defaultValue =
                  "={\n\t\"$schema\": \"http://json-schema.org/draft-07/schema#\",\n    \"type\": \"object\",\n    \"properties\": {}\n}",
              condition =
                  @TemplateProperty.PropertyCondition(
                      property = "TaskTypeMode",
                      equals = "integrated"))
          String TaskTypeMetadataSchema,
      @TemplateProperty(
              label = "Metadata UI Schema ",
              description =
                  "JSON UI Schema for Metadata (ExtendedData) of all Tasks of this TaskType",
              group = "tasktype",
              type = TemplateProperty.PropertyType.Text,
              optional = true,
              condition =
                  @TemplateProperty.PropertyCondition(
                      property = "TaskTypeMode",
                      equals = "integrated"))
          String TaskTypeMetadataUiSchema,
      @TemplateProperty(
              label = "Permission Schema",
              description =
                  "JSON Schema for Permissions (Eligibility) of all Tasks of this TaskType",
              group = "tasktype",
              type = TemplateProperty.PropertyType.Text,
              optional = true,
              condition =
                  @TemplateProperty.PropertyCondition(
                      property = "TaskTypeMode",
                      equals = "integrated"))
          String TaskTypePermissionSchema,
      @TemplateProperty(
              label = "Name",
              description =
                  "Each task name should be unique to enable the user to difference between Task instances. This is no technical requirement, though.",
              group = "task",
              constraints = @TemplateProperty.PropertyConstraints(notEmpty = true))
          String TaskName,
      @TemplateProperty(
              label = "Description",
              description = "Description of the specific Task instance",
              group = "task",
              constraints = @TemplateProperty.PropertyConstraints(notEmpty = true))
          String TaskDescription,
      @TemplateProperty(
              label = "Metadata",
              description =
                  "Metadata of the specific Task instance. Must match JSON Metadata Schema of the TaskType",
              group = "task",
              type = TemplateProperty.PropertyType.Text,
              feel = FeelMode.required,
              defaultValue = "={\"site_id\": site_id}")
          String TaskMetadata,
      @TemplateProperty(
              label = "Data",
              description =
                  "Data for completion of the specific Task instance. May be used for predefined/default values. Must match JSON Schema of the TaskType.",
              group = "task",
              type = TemplateProperty.PropertyType.Text,
              feel = FeelMode.required,
              defaultValue = "={\"aTextValue\": \"Here can be Data you need for a Process\"}")
          String TaskData,
      @TemplateProperty(
              label = "Permission",
              description =
                  "This needs to be a a list of group names matching a specific schema (see docs)",
              group = "task",
              type = TemplateProperty.PropertyType.Text,
              feel = FeelMode.required,
              defaultValue = "={\n\t\"groups\": [\"DEMO\"]\n}")
          String TaskPermission,
      @TemplateProperty(
              group = "task",
              defaultValue = "=0",
              label = "Task Priority default value",
              description =
                  "The priority of the specific task instance. This is just a numeric value used for sorting in the UI, currently.")
          String TaskPriority) {}

  record ManagedExecution(
      @TemplateProperty(
              label = "Creating task listener",
              description = "Defines the listener job type for the creating event.",
              group = "connector",
              type = TemplateProperty.PropertyType.Hidden,
              defaultValue = "utl-creating",
              binding =
                  @TemplateProperty.PropertyBinding(
                      type = ZEEBE_TASK_LISTENER,
                      eventType = "creating"))
          String TaskListenerCreating,
      @TemplateProperty(
              label = "Assigning task listener",
              description = "Defines the listener job type for the assigning event.",
              group = "connector",
              type = TemplateProperty.PropertyType.Hidden,
              defaultValue = "utl-assigning",
              binding =
                  @TemplateProperty.PropertyBinding(
                      type = ZEEBE_TASK_LISTENER,
                      eventType = "assigning"))
          String TaskListenerAssigning,
      @TemplateProperty(
              label = "Updating task listener",
              description = "Defines the listener job type for the updating event.",
              group = "connector",
              type = TemplateProperty.PropertyType.Hidden,
              defaultValue = "utl-updating",
              binding =
                  @TemplateProperty.PropertyBinding(
                      type = ZEEBE_TASK_LISTENER,
                      eventType = "updating"))
          String TaskListenerUpdating,
      @TemplateProperty(
              label = "Completing task listener",
              description = "Defines the listener job type for the completing event.",
              group = "connector",
              type = TemplateProperty.PropertyType.Hidden,
              defaultValue = "utl-completing",
              binding =
                  @TemplateProperty.PropertyBinding(
                      type = ZEEBE_TASK_LISTENER,
                      eventType = "completing"))
          String TaskListenerCompleting,
      @TemplateProperty(
              group = "connector",
              type = TemplateProperty.PropertyType.Hidden,
              defaultValue = "example-cancel-handler",
              binding =
                  @TemplateProperty.PropertyBinding(
                      type = ZEEBE_TASK_LISTENER,
                      eventType = "canceling"))
          String TaskListenerCanceling,
      @TemplateProperty(
              group = "connector",
              label = "Message correlation key",
              feel = FeelMode.required,
              defaultValue = "=uuid()")
          String MessageCorrelationKey,
      @TemplateProperty(
              type = TemplateProperty.PropertyType.Hidden,
              binding = @TemplateProperty.PropertyBinding(type = ZEEBE_USER_TASK))
          String execution) {}

  record ManagedVersion(
      @TemplateProperty(
              group = "connector",
              type = TemplateProperty.PropertyType.Hidden,
              defaultValue = "2",
              binding =
                  @TemplateProperty.PropertyBinding(
                      type = ZEEBE_TASK_HEADER,
                      key = "elementTemplateVersion"))
          String version) {}

  record LegacyVersion(
      @TemplateProperty(
              group = "connector",
              type = TemplateProperty.PropertyType.Hidden,
              defaultValue = "1",
              binding =
                  @TemplateProperty.PropertyBinding(
                      type = ZEEBE_TASK_HEADER,
                      key = "elementTemplateVersion"))
          String version) {}

  record Headers(
      @TemplateProperty(
              group = "connector",
              type = TemplateProperty.PropertyType.Hidden,
              defaultValue = "io.camunda.example.user-task",
              binding =
                  @TemplateProperty.PropertyBinding(
                      type = ZEEBE_TASK_HEADER,
                      key = "elementTemplateId"))
          String id) {}

  record Output(
      @TemplateProperty(
              group = "output",
              label = "Result variable",
              binding = @TemplateProperty.PropertyBinding(type = ZEEBE_TASK_HEADER))
          String resultVariable,
      @TemplateProperty(
              group = "output",
              label = "Result expression",
              type = TemplateProperty.PropertyType.Text,
              feel = FeelMode.required,
              binding = @TemplateProperty.PropertyBinding(type = ZEEBE_TASK_HEADER))
          String resultExpression) {}

  @Test
  void legacyTemplateHasNoExecutionBindingAndClones() {
    var template = generator.generate(LegacyUserTask.class).getFirst();

    assertThat(template.version()).isEqualTo(1756883137696L);
    assertThat(template.entriesVisible()).isFalse();
    assertThat(template.appliesTo()).containsExactly(TASK.getName());
    assertThat(template.elementType().value()).isEqualTo(USER_TASK.getName());
    assertThat(template.properties())
        .noneMatch(p ->
            p.getBinding() instanceof ZeebeUserTask
                || p.getBinding() instanceof ZeebeTaskListener
                || p.getBinding() instanceof ZeebeTaskDefinition);
    assertThat(header(template, "elementTemplateVersion").getValue()).isEqualTo("1");
    assertThat(property(template, "TaskName").getBinding()).isEqualTo(new ZeebeInput("TaskName"));
    assertThat(mapper.<JsonNode>valueToTree(ElementTemplateBuilder.from(template).build()))
        .isEqualTo(mapper.<JsonNode>valueToTree(template));
  }

  @Test
  void targetShapeAndAllListeners() {
    var template = generator.generate(ManagedUserTask.class).getFirst();
    JsonNode json = mapper.valueToTree(template);
    assertThat(template.version()).isEqualTo(VERSION);
    assertThat(json.path("entriesVisible").booleanValue()).isFalse();
    assertThat(template.appliesTo()).containsExactly(TASK.getName());
    assertThat(template.elementType().value()).isEqualTo(USER_TASK.getName());
    assertThat(template.groups())
        .extracting(PropertyGroup::id)
        .containsExactly("tasktype", "task", "connector", "output");
    assertThat(template.groups().getLast().label()).isEqualTo("Output");
    assertThat(template.properties())
        .extracting(Property::getId)
        .filteredOn(id -> id != null)
        .doesNotHaveDuplicates();
    var markers =
        template.properties().stream()
            .filter(p -> p.getBinding() instanceof ZeebeUserTask)
            .toList();
    assertThat(markers).hasSize(1);
    JsonNode marker = mapper.valueToTree(markers.getFirst());
    assertThat(marker.path("type").asText()).isEqualTo("Hidden");
    assertThat(marker.has("value")).isFalse();
    assertThat(marker.has("feel")).isFalse();
    var listeners =
        template.properties().stream()
            .filter(p -> p.getBinding() instanceof ZeebeTaskListener)
            .toList();
    assertThat(listeners).hasSize(5);
    for (var listener : listeners) {
      JsonNode node = mapper.valueToTree(listener);
      var eventType = node.path("binding").path("eventType").asText();
      assertThat(node.path("value").asText())
          .isEqualTo("canceling".equals(eventType) ? "example-cancel-handler" : "utl-" + eventType);
      assertThat(node.has("feel")).isFalse();
      assertThat(node.path("binding").has("retries")).isFalse();
    }
    assertThat(header(template, "elementTemplateVersion").getValue()).isEqualTo("2");
    assertThat(header(template, "elementTemplateId").getValue())
        .isEqualTo("io.camunda.example.user-task");
    assertThat(template.properties()).noneMatch(p -> p.getBinding() instanceof ZeebeTaskDefinition);
    assertThat(property(template, "TaskTypeId").getBinding())
        .isEqualTo(new ZeebeInput("TaskTypeId"));
    assertThat(property(template, "TaskTypeId").getCondition()).isNotNull();
    assertThat(property(template, "TaskTypeId").getConstraints()).isNotNull();
    assertThat(property(template, "TaskTypeSchema").getFeel()).isEqualTo(FeelMode.required);
    assertThat(header(template, "resultVariable")).isNotNull();
    assertThat(header(template, "resultExpression")).isNotNull();
    assertThat(template.id()).isEqualTo("example.user-task");
    assertThat(property(template, "TaskTypeMode").getValue()).isEqualTo("integrated");
    assertThat(property(template, "MessageCorrelationKey").getValue()).isEqualTo("=uuid()");
    assertThat(template.properties().indexOf(property(template, "TaskTypeMode")))
        .isLessThan(template.properties().indexOf(property(template, "TaskTypeId")));
    assertThat(mapper.<JsonNode>valueToTree(ElementTemplateBuilder.from(template).build()))
        .isEqualTo(json);
  }

  @ElementTemplate(
      id = "minimal",
      name = "Minimal user task",
      elementTypes =
          @ElementTemplate.ConnectorElementType(appliesTo = TASK, elementType = USER_TASK))
  static class MinimalUserTask {}

  @Test
  void standaloneDescriptorHasNoImplicitProperties() {
    assertThat(generator.generate(MinimalUserTask.class).getFirst().properties()).isEmpty();
  }

  @Test
  void bothVariantsMatchTheExpectedJson() throws Exception {
    var examples =
        Map.of(
            LegacyUserTask.class, "legacy-user-task.json",
            ManagedUserTask.class, "managed-user-task.json");
    for (var example : examples.entrySet()) {
      JsonNode actual = mapper.valueToTree(generator.generate(example.getKey()).getFirst());
      try (var fixture = getClass().getResourceAsStream("/templates/" + example.getValue())) {
        assertThat(fixture).isNotNull();
        assertThat(actual).isEqualTo(mapper.readTree(fixture));
      }
    }
  }

  @Test
  void markerOnlyTemplateClonesAndMarkerIsIdempotent() {
    var original =
        ElementTemplateBuilder.createUserTask()
            .id("user-task")
            .name("User task")
            .version(VERSION)
            .entriesVisible(false)
            .appliesTo(TASK)
            .elementType(USER_TASK)
            .userTask()
            .userTask()
            .build();
    var copy = ElementTemplateBuilder.from(original).build();
    assertThat(mapper.<JsonNode>valueToTree(copy))
        .isEqualTo(mapper.<JsonNode>valueToTree(original));
    assertThat(copy.properties()).hasSize(1);
    var compatibility =
        new io.camunda.connector.generator.dsl.ElementTemplate(
            original.id(),
            original.name(),
            original.version(),
            original.category(),
            original.documentationRef(),
            original.engines(),
            original.description(),
            original.keywords(),
            original.appliesTo(),
            original.elementType(),
            original.groups(),
            original.properties(),
            original.icon(),
            original.steps(),
            original.presets(),
            original.configurationTemplates());
    assertThat(mapper.valueToTree(compatibility).has("entriesVisible")).isFalse();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "created", "start"})
  void rejectsInvalidListenerEvents(String event) {
    assertThatThrownBy(() -> new ZeebeTaskListener(event))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsIncompatibleExecutionBindings() {
    var listener =
        HiddenProperty.builder()
            .binding(new ZeebeTaskListener("canceling"))
            .value("cancel-handler")
            .build();
    var marker = HiddenProperty.builder().binding(new ZeebeUserTask()).build();
    var taskType = HiddenProperty.builder().binding(ZeebeTaskDefinition.TYPE).value("job").build();

    assertThatThrownBy(() ->
            ElementTemplateBuilder.createUserTask()
                .id("test")
                .name("Test")
                .properties(listener)
                .build())
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("explicit zeebe:userTask");
    assertThatThrownBy(() ->
            ElementTemplateBuilder.createUserTask()
                .id("test")
                .name("Test")
                .properties(taskType, marker)
                .build())
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("zeebe:taskDefinition");
    assertThatThrownBy(() ->
            ElementTemplateBuilder.createOutbound()
                .id("test")
                .name("Test")
                .appliesTo(TASK)
                .elementType(SERVICE_TASK)
                .properties(taskType, marker, listener)
                .build())
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("require bpmn:UserTask");
  }

  private static Property header(
      io.camunda.connector.generator.dsl.ElementTemplate template, String key) {
    return template.properties().stream()
        .filter(p -> p.getBinding().equals(new ZeebeTaskHeader(key)))
        .findFirst()
        .orElseThrow();
  }

  private static Property property(
      io.camunda.connector.generator.dsl.ElementTemplate template, String id) {
    return template.properties().stream()
        .filter(p -> id.equals(p.getId()))
        .findFirst()
        .orElseThrow();
  }
}
