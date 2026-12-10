# Element Template Generator

This is a tool to generate [element templates](https://docs.camunda.io/docs/components/connectors/custom-built-connectors/connector-templates/)
from Java Connector classes and standalone User Task descriptors.

> **Annotations:** the annotations that configure the generator (`@ElementTemplate`, `@TemplateProperty`,
> `@TemplateDocumentProperty`, ...) are defined in the
> [`element-template-generator-annotations`](../annotations) module. Their reference, including
> attributes, defaults and examples, is in the [annotations README](../annotations/README.md).

## Prerequisites

Annotate the class passed to the generator with `@ElementTemplate`.

- For Connectors, use an implementation class annotated with `@OutboundConnector`
  or `@InboundConnector`. For class-based inputs, supply the data models used to
  deserialize the input JSON. Outbound functions typically call `bindVariables`.
- For a [standalone User Task](../annotations/README.md#user-task-templates), use
  a plain descriptor class targeting `BpmnType.USER_TASK`. Declare input models
  in `inputDataClass`. The descriptor needs no Connector SDK interface.

## Usage

For most use cases, we recommend using the [Maven plugin](../maven-plugin) to invoke the Template Generator.

The Java API returns one template per configured element type. For example,
given the [User Task descriptors](../annotations/README.md#user-task-templates):

```java
var generator = new io.camunda.connector.generator.java.ClassBasedTemplateGenerator();
var jobWorkerTemplates = generator.generate(JobWorkerTask.class);
var managedTemplates = generator.generate(ManagedTask.class);
```

For a Connector, pass its implementation class to the same `generate` method.
Use Jackson with `ElementTemplateModule` to serialize the result.

## Default type mapping

Without additional annotations, the generator converts the Connector input data model using the default
rules. See [Property types](../annotations/README.md#property-types) for the mapping table and for
customization via `@TemplateProperty`.

## Additional default properties

Standalone User Tasks contain only the properties declared by the template author.
The generator skips Connector metadata, result mappings, error handling, retries
and activation properties for these tasks. The defaults below apply to Connectors.

### Outbound connectors
- `errorExpression` - Expression that is evaluated to determine if the Connector invocation failed.
- `resultVariable` - Name of the variable that is used to store the Connector invocation result.
- `resultExpression` - Expression that is evaluated to determine the Connector invocation result.

### Inbound connectors
- `resultVariable` - Name of the variable that is used to store the Connector invocation result.
- `resultExpression` - Expression that is evaluated to determine the Connector invocation result.
- `activationCondition` - Expression that is evaluated to determine if the Connector should be invoked.
- `correlationKeyExpression` - Expression that is evaluated to determine the correlation key from the inbound message payload.
- `correlationKey` - Message correlation key, compared against the `correlationKeyExpression` result during message correlation.
- `messageIdExpression` - Expression that is evaluated to determine the message ID from the process instance variables.

Message-related properties are only added to templates that target element types which contain messages,
like message start events or message catch events.

## Property binding

User Tasks and outbound Connectors default to `zeebe:input`. Inbound Connectors
default to `zeebe:property`. Use `@TemplateProperty.binding` to customize the name
or declare a `zeebe:taskHeader`. For a Camunda-managed User Task, explicitly
declare a hidden `zeebe:userTask` marker and any `zeebe:taskListener` bindings.
See the [binding reference](../annotations/README.md#property-bindings).

## Element Template DSL

This module defines a DSL for building element templates programmatically. The starting point is the
`ElementTemplate` class. You can use the DSL directly to build the template and then invoke
the `build` method. The resulting `ElementTemplate` object can be serialized to JSON using Jackson
(pre-configured) or any other JSON library (would require custom configuration).
