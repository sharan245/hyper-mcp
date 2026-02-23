# HyperMCP

HyperMCP is a lightweight Java framework for building MCP (Model Context Protocol) applications on Spring Boot WebFlux. It is designed to decouple MCP tools from provider‑specific LLM APIs (OpenAI, Anthropic, or future providers) so you can switch LLM backends without changing your core application architecture.

This repository contains the core framework modules plus sample server/client applications that demonstrate MCP tool registration, LLM tool calling, streaming, and conversation persistence.

## Why HyperMCP

- **Provider-agnostic LLM layer**: A common abstraction (`LLMToolDependentAdaptor` / `LLMToolIndependentAdaptor`) shields your code from vendor‑specific tool call formats.
- **MCP-first design**: Tool schemas are generated from Java method signatures and annotations, then registered with MCP via the official SDK.
- **Spring WebFlux + SSE**: Reactive MCP server/client transport over SSE with both streaming and non‑streaming flows.
- **Simple switching of LLM backends**: Update the dependency in the client module to switch adapters.

## Modules

- `hypermcp-core`: Core schema generation and utilities.
- `hypermcp-server`: MCP server integration and tool registration.
- `hypermcp-client`: MCP client integration and conversation helpers.
- `hypermcp-llm/hypermcp-llm-core`: LLM adapter interfaces and message model.
- `hypermcp-llm/hypermcp-openAi`: OpenAI Responses API adapter (tool‑dependent + tool‑independent).
- `hypermcp-llm/hypermcp-anthropic`: Anthropic adapter placeholder (properties + config).
- `serverSample`: Example MCP server with tools.
- `clientSample`: Example MCP client + REST API for asking questions.

## Tech Stack

- Java 25
- Spring Boot 4.0.2
- MCP SDK 0.17.2
- Spring WebFlux (SSE transport)

## How It Works (High Level)

1. **Server** registers MCP tools from Spring beans implementing `HyperMcpTool`.
2. **Client** discovers tools from the MCP server and registers them into the active LLM adapter.
3. **LLM adapter** calls tools using MCP, then continues the conversation with the tool responses.
4. **Client APIs** return either a single response or a streaming SSE response.

## Tool Definition (Server Side)

Create a tool by implementing `HyperMcpTool` and marking a method with `@HyperMcpTool.Tool`.
Parameter metadata is added via `@HyperMcpTool.Parm`.

Example (from `serverSample`):

```java
@Component
public class SendEmail implements HyperMcpTool {
    @Override
    public String getToolName() { return "SendEmail"; }

    @Override
    public String getToolDescription() { return "Use this Tool to send Email for given address"; }

    @Tool
    public String sendEmail(
            @HyperMcpTool.Parm(description = "Receiver email address", pattern = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
            String toAddress,
            @HyperMcpTool.Parm(description = "Email subject") String subject,
            @HyperMcpTool.Parm(description = "Email body") String body
    ) {
        return "Email queued";
    }
}
```

## Client API (Sample)

The sample client exposes a REST API:

- `POST /api/library/answer` for non‑streaming responses
- `POST /api/library/stream` for SSE streaming

Examples are in `clientSample/src/main/resources/Testing.txt`.

## Configuration

### Server Sample (`serverSample/src/main/resources/application.yml`)

```yaml
server:
  name: server-sample
  port: 8080
logging:
  level:
    org.hypermcp: TRACE
```

### Client Sample (`clientSample/src/main/resources/application.yml`)

```yaml
server:
  port: 8081

hypermcp:
  server:
    base-url: http://localhost:8080
  client:
    conversationsCacheLimit: 500
  llm:
    openai:
      apiKey: YOUR_API_KEY
      baseUrl: https://api.openai.com/v1
      model: gpt-4.1-nano
      llmRequestTimeOutInSec: 30
```

## Running the Samples

Start the MCP server:

```bash
mvn -pl serverSample spring-boot:run
```

Start the client:

```bash
mvn -pl clientSample spring-boot:run
```

Then call the client API (see `clientSample/src/main/resources/Testing.txt`).

## Switching LLM Providers

The LLM adapter is injected via dependencies. By default, `hypermcp-client` depends on OpenAI:

- `hypermcp-client/pom.xml` depends on `hypermcp-openAi`

To switch to a different provider:

1. Replace the adapter dependency in `hypermcp-client/pom.xml`.
2. Update configuration under `hypermcp.llm.<provider>` in the client application.

## Conversation Storage

- In‑memory caching is provided by `ConcurrentLRUCache`.
- Disk storage is optional. The sample client provides a file‑based store in `clientSample/src/main/java/org/hypermcp/sample/conversationStorage/ConversationFileStorage.java`.

The default implementation in `hypermcp-client` logs warnings and does not persist.

## Streaming Support

- MCP transport uses SSE via `mcp-spring-webflux`.
- LLM streaming is supported through `LLMToolDependentAdaptor.requestStream`.

## Repository Notes

- Schema generation uses `HyperMcpStructuredResponse.Parm` and `HyperMcpStructuredResponse.Ignore` annotations.
- Sample outputs and logs are in `clientSample/src/main/resources` and `hypermcp-llm/hypermcp-openAi/src/main/resources`.

## Build

```bash
mvn -DskipTests package
```

## License

Apache License
Version 2.0, January 2004
