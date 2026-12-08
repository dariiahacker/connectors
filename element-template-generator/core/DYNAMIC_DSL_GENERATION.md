# Dynamic Template Generation via DSL (No Annotations)

## Goal

Check whether ETG can generate element templates from runtime values (Task Type payloads)
without using `@OutboundConnector`, `@ElementTemplate`, or any annotation-based static classes.

## Result

Yes. Runtime generation works through the DSL.

Implemented proof in:
`core/src/test/java/io/camunda/connector/generator/dsl/DynamicDslGenerationTest.java`

The test builds templates from request-like JSON at runtime and validates output schema
with the existing validator module (`SchemaRule`).

## How dynamic generation is done on this branch

Core classes used:

- `ElementTemplateBuilder`
- `PropertyGroup`
- `StringProperty`, `NumberProperty`, `BooleanProperty`, `TextProperty`, `DropdownProperty`,
  `HiddenProperty`
- `PropertyBinding.ZeebeInput`, `PropertyBinding.ZeebeTaskHeader`
- `PropertyCondition.Equals`
- `PropertyConstraints`
- `ElementTemplateModule` (serialization)
- `SchemaRule` from `element-template-validator` (schema check)

Runtime values provided directly in code (no annotation metadata):

- template root metadata (`id`, `name`, `description`, `version`)
- dynamic groups
- dynamic property list based on runtime schema-like input
- dynamic dropdown choices
- dynamic connector headers
- dynamic FEEL strings

This branch proves that template assembly can be runtime-driven and does not need
annotation-defined static connector classes.

## Existing tests in this spike

- runtime metadata propagation
- dynamic property shape/type mapping
- required/optional mapping behavior
- condition and dropdown serialization
- header and FEEL string propagation
- generation isolation across different requests
- schema conformance through `SchemaRule`

## Current branch gaps for User Task templates

### Job Worker User Task target

- `BpmnType.USER_TASK` is not available on this branch.
- `entriesVisible` is not available on this branch root model.
- outbound builder requires `.type(...)`, which emits `zeebe:taskDefinition`; this does not
  match the marker-free Job Worker User Task template shape.

### Camunda User Task with listeners target

- `zeebe:userTask` binding type is not available on this branch.
- `zeebe:taskListener` binding type is not available on this branch.
- listener event properties (`creating`, `assigning`, `updating`, `completing`) are therefore
  not generatable in this branch's DSL model.

## Run

```bash
cd /Users/Dariia.Shumeiko/github/connectors/element-template-generator
mvn -f ../pom.xml -pl element-template-generator/core -am -Dtest=DynamicDslGenerationTest -Dsurefire.failIfNoSpecifiedTests=false test
```


