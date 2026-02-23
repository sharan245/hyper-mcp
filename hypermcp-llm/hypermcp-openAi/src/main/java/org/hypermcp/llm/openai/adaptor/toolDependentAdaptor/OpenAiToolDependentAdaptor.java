package org.hypermcp.llm.openai.adaptor.toolDependentAdaptor;

import com.openai.core.http.AsyncStreamResponse;
import com.openai.helpers.ResponseAccumulator;
import com.openai.models.responses.*;
import io.modelcontextprotocol.spec.McpSchema;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.llm.api.LLMToolDependentAdaptor;
import org.hypermcp.llm.api.Message;
import org.hypermcp.llm.openai.Properties;
import org.hypermcp.llm.openai.adaptor.OpenAiAdaptorUtil;
import org.hypermcp.llm.openai.serializer.MessageSerializer;
import org.hypermcp.llm.openai.serializer.SchemaSerializer;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;

@Slf4j
@Component
public class OpenAiToolDependentAdaptor implements LLMToolDependentAdaptor {

    private final Properties properties;
    private final SchemaSerializer schemaSerializer;
    private final OpenAiAdaptorUtil openAiAdaptorUtil;

    private final List<FunctionTool> functionTools;
    private Function<McpSchema.CallToolRequest, String> executeTool;

    public OpenAiToolDependentAdaptor(
            Properties properties,
            SchemaSerializer schemaSerializer,
            OpenAiAdaptorUtil openAiAdaptorUtil
    ) {
        this.openAiAdaptorUtil = openAiAdaptorUtil;
        this.properties = properties;
        this.schemaSerializer = schemaSerializer;

        this.functionTools = new ArrayList<>();
        this.executeTool = _ -> {
            throw new UnsupportedOperationException("Tool Execution, Must be registered");
        };
    }

    @Override
    public void registerTools(List<McpSchema.Tool> tools) {
        functionTools.clear();
        functionTools.addAll(this.schemaSerializer.generateToolCall(tools));
    }

    @Override
    public void registerExecuteTool(Function<McpSchema.CallToolRequest, String> executeTool) {
        this.executeTool = executeTool;
    }


    @Override
    public Response request(@NonNull Request request) {
        return new RecursiveToolExecution(
                request,
                this
        ).execute();
    }

/*    @Override
    public Flux<StreamEvent> requestStream(@NonNull Request request) {
        return Flux.create(sink ->
                        new RecursiveToolExecution(request, this)
                                .executeStream(sink)
                , FluxSink.OverflowStrategy.BUFFER);
    }*/

    @Override
    public Flux<StreamEvent> requestStream(@NonNull Request request) {
        return Flux.push(emitter ->
                new RecursiveToolExecution(request, this).executeStream(emitter)
        );
    }

    private static class RecursiveToolExecution {
        private String conversationId;
        private Message<String> finalResponse;

        private final List<Message<String>> conversations;//input conversation + llm response
        private final List<Message.AssistantToolCall> assistantToolCallsTracker;
        private final OpenAiToolDependentAdaptor adaptor;

        //for stream
        private final StringBuilder finalTextBuilder = new StringBuilder();

        private RecursiveToolExecution(
                Request request,
                OpenAiToolDependentAdaptor openAiToolDependentAdaptor) {

            this.conversationId = request.previousConversationsId();
            this.conversations = new ArrayList<>(request.conversations());

            this.adaptor = openAiToolDependentAdaptor;
            this.assistantToolCallsTracker = new ArrayList<>();
        }

        private Response execute() {
            recursiveCall(adaptor.openAiAdaptorUtil.createInitialConversation(conversationId, conversations));
            return Response.builder()
                    .llmResponse(finalResponse)
                    .conversations(conversations)
                    .conversationsId(conversationId)
                    .build();
        }

        private void executeStream(FluxSink<StreamEvent> emitter) {
            recursiveStream(
                    adaptor.openAiAdaptorUtil.createInitialConversation(conversationId, conversations),
                    emitter
            );
        }

        private void recursiveStream(
                List<ResponseInputItem> inputItems,
                FluxSink<StreamEvent> emitter
        ) {
            if (emitter.isCancelled()) {
                return;
            }

            ResponseCreateParams.Builder builder = createParam(inputItems);
            adaptor.functionTools.forEach(builder::addTool);

            emitter.next(new StreamEvent.Token("Sending Request to OpenAI ", false));
            AsyncStreamResponse<ResponseStreamEvent> stream = adaptor.openAiAdaptorUtil.streamAsyncAnswerFromOpenAi(builder.build());

            emitter.onDispose(() -> {
                log.debug("Client disconnected. Closing OpenAI stream.");
                stream.close();
            });

            stream.subscribe(new AsyncStreamResponse.Handler<>() {

                @Override
                public void onComplete(@NonNull Optional<Throwable> error) {
                    error.ifPresent(emitter::error);
                }

                @Override
                public void onNext(ResponseStreamEvent event) {
                    if (emitter.isCancelled()) {
                        stream.close();
                        return;
                    }

                    if (log.isTraceEnabled()) {
                        log.trace("Open Ai response: {}", event);
                    }

                    // Stream text tokens immediately
                    if (event.isFunctionCallArgumentsDelta()) {
                        emitter.next(new StreamEvent.Token("Executing Function Call", false));
                    } else if (event.isOutputTextDelta()) {
                        String output = event.asOutputTextDelta().delta();
                        finalTextBuilder.append(output);
                        emitter.next(new StreamEvent.Token(output, true));
                    }

                    //When response completes
                    if (event.isCompleted()) {
                        com.openai.models.responses.Response response = event.completed()
                                .map(ResponseCompletedEvent::response)
                                .orElseThrow(() -> new UnsupportedOperationException("OpenAI API Completed with out response"));

                        conversationId = response.id();
                        List<ResponseInputItem> toolCalls = handleToolCall(response);

                        if (!toolCalls.isEmpty()) {
                            //recursive call for tool execution
                            recursiveStream(toolCalls, emitter);
                        } else {

                            // ✅ Final assistant message
                            finalResponse = Message.assistantMessage(
                                    finalTextBuilder.toString(),
                                    assistantToolCallsTracker
                            );
                            log.trace("Tool Dependent Response: {}", finalResponse);

                            conversations.add(finalResponse);

                            emitter.next(new StreamEvent.Completed(finalResponse()));
                            emitter.complete();
                        }
                    }
                }
            });
        }


        private void recursiveCall(List<ResponseInputItem> inputItems) {
            if (log.isTraceEnabled()) {
                log.trace("Tool Dependent Request : {}", inputItems);
            }

            ResponseCreateParams.Builder builder = createParam(inputItems);
            adaptor.functionTools.forEach(builder::addTool);

            ResponseAccumulator responseAccumulator = adaptor.openAiAdaptorUtil.streamAsyncAccumulatedAnswerFromOpenAi(builder.build());
            conversationId = responseAccumulator.response().id();

            List<ResponseInputItem> toolCallResponse = handleToolCall(responseAccumulator.response());
            if (!toolCallResponse.isEmpty()) {//if tool call
                //recursion until all tool calls are completed
                recursiveCall(toolCallResponse);
            } else { // not a tool call, final response
                finalResponse = Message.assistantMessage(
                        responseAccumulator.response().output().getFirst().asMessage().content().getFirst().asOutputText().text(),
                        assistantToolCallsTracker
                );
                if (log.isTraceEnabled()) {
                    log.trace("Tool Dependent Response: {}", finalResponse);
                }
                conversations.add(finalResponse);
            }
        }

        private LLMToolDependentAdaptor.Response finalResponse() {
            return LLMToolDependentAdaptor.Response.builder()
                    .llmResponse(finalResponse)
                    .conversations(conversations)
                    .conversationsId(conversationId)
                    .build();
        }

        private ResponseCreateParams.Builder createParam(List<ResponseInputItem> inputItems) {
            return ResponseCreateParams.builder()
                    .model(adaptor.properties.getModel())
                    .previousResponseId(Optional.ofNullable(conversationId))
                    .input(ResponseCreateParams.Input.ofResponse(inputItems))
                    .parallelToolCalls(true);
        }

        private List<ResponseInputItem> handleToolCall(com.openai.models.responses.Response response) {
            List<ResponseInputItem> responseInputItems = new ArrayList<>();

            response.output()
                    .stream().filter(ResponseOutputItem::isFunctionCall)
                    .forEach(responseOutputItem -> assistantToolCallsTracker.add(MessageSerializer.outputFunctionCallRequestMessage(responseOutputItem.asFunctionCall())));

            response.output().forEach(responseOutputItem -> {
                if (responseOutputItem.isFunctionCall()) {
                    ResponseFunctionToolCall functionCall = responseOutputItem.asFunctionCall();
                  /*  responseInputItems.add(  // don't add the tool call request back, if we are using previous conversation id
                            ResponseInputItem.ofFunctionCall(functionCall)
                    );
                    */

                    log.trace("Executing Function Call {}", functionCall);

                    ResponseInputItem.FunctionCallOutput functionCallOutput = ResponseInputItem.FunctionCallOutput.builder()
                            .callId(functionCall.callId())
                            .output(adaptor.executeTool.apply(adaptor.schemaSerializer.generateToolCallRequest(functionCall)))
                            .build();
                    responseInputItems.add(ResponseInputItem.ofFunctionCallOutput(functionCallOutput));
                    assistantToolCallsTracker.add(MessageSerializer.outputFunctionCallResponseMessage(functionCall.name(), functionCallOutput));

                    log.trace("Completed Executing Function Call response {}", functionCallOutput);
                }
            });
            return responseInputItems;
        }
    }

}
