package org.hypermcp.llm.openai.configuration;

import com.openai.client.OpenAIClientAsync;
import com.openai.client.OpenAIClientAsyncImpl;
import com.openai.client.okhttp.OkHttpClient;
import com.openai.core.ClientOptions;
import com.openai.core.RequestOptions;
import com.openai.core.http.HttpClient;
import com.openai.core.http.HttpRequest;
import com.openai.core.http.HttpRequestBody;
import com.openai.core.http.HttpResponse;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.llm.openai.Properties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Created by: Sharan MH
 * on: 19/02/26
 */

@Slf4j
@Configuration
@EnableConfigurationProperties(Properties.class)
public class OpenAiConfiguration {
    private final Properties properties;

    public OpenAiConfiguration(Properties properties) {
        this.properties = properties;
        log.trace(properties.toString());
    }

    @Bean
    public OpenAIClientAsync openAIAsyncClient() {
        ClientOptions.Builder clientOptionBuilder = ClientOptions.builder();
        HttpClient loggingHttpClient = OkHttpClient.builder().timeout(clientOptionBuilder.timeout()).build();

        if (log.isTraceEnabled()) {
            log.trace("Ok http client logging enabled using LoggingHttpClient");
            loggingHttpClient =new LoggingHttpClient(loggingHttpClient);
        }

        ClientOptions clientOptions = clientOptionBuilder.httpClient(loggingHttpClient)
                .apiKey(properties.getApiKey())
                .baseUrl(properties.getBaseUrl())
                .build();

        return new OpenAIClientAsyncImpl(clientOptions);
    }


    @Bean
    public RequestOptions openAiRequestOptions() {
        return RequestOptions.builder().timeout(Duration.ofSeconds(properties.getLlmRequestTimeOutInSec())).responseValidation(false).build();
    }

    private record LoggingHttpClient(HttpClient delegate) implements HttpClient {

        @Override
        @NonNull
        public HttpResponse execute(@NonNull HttpRequest request, @NonNull RequestOptions requestOptions) {
            logRequestBody(request);
            return delegate.execute(request, requestOptions);
        }

        @Override
        @NonNull
        public HttpResponse execute(@NonNull HttpRequest request) {
            logRequestBody(request);
            return delegate.execute(request);
        }

        @Override
        @NonNull
        public CompletableFuture<HttpResponse> executeAsync(@NonNull HttpRequest request, @NonNull RequestOptions requestOptions) {
            logRequestBody(request);
            return delegate.executeAsync(request, requestOptions);
        }

        @Override
        @NonNull
        public CompletableFuture<HttpResponse> executeAsync(@NonNull HttpRequest request) {
            logRequestBody(request);
            return delegate.executeAsync(request);
        }

        @Override
        public void close() {
            delegate.close();
        }

        private void logRequestBody(HttpRequest request) {
            try {
                HttpRequestBody body = request.body(); //note: body should not be closed or else it wil be consumed
                if (body == null) {
                    log.trace("OpenAI HTTP {} {} body=<empty>", request.method(), request.url());
                    return;
                }
                if (!body.repeatable()) {
                    log.trace("OpenAI HTTP {} {} body=<non-repeatable>", request.method(), request.url());
                    return;
                }
                try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                    body.writeTo(output);
                    String payload = output.toString(StandardCharsets.UTF_8);
                    log.trace("OpenAI HTTP {} {} body={}", request.method(), request.url(), payload);
                } catch (Exception e) {
                    log.warn("Failed to log OpenAI HTTP request body for {} {}", request.method(), request.url(), e);
                }
            } catch (Exception e) {
                log.warn("Failed to log OpenAI HTTP request body for {} {}",
                        request.method(), request.url(), e);
            }
        }
    }

}
