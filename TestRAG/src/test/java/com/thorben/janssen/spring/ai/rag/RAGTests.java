package com.thorben.janssen.spring.ai.rag;

import com.thorben.janssen.spring.ai.rag.service.ChatController;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.ollama.management.ModelManagementOptions;
import org.springframework.ai.ollama.management.PullModelStrategy;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@SpringBootTest
class RAGTests {

	private static final Logger logger = LoggerFactory.getLogger(RAGTests.class);

	@Autowired
    private ChatController chatController;

    @Value("classpath:/input/chatclient.adoc")
    private Resource inputFile;

	@Test
	void questionAnswerAdvisor() throws IOException {
        var question = "Can Spring AI stream the LLM's response?";
        var response = chatController.chat_QuestionAnswerAdvisor(question);

        var evaluator = FactCheckingEvaluator.builder(minicheckChatClientBuilder()).build();

        // Use empty context or provide own Documents
        var docs = new ArrayList<Document>();
//        docs.add(Document.builder().text(inputFile.getContentAsString(Charset.defaultCharset())).build());

        var evalRequest = new EvaluationRequest(docs,
                                                response.getResult().getOutput().getText());
        var evalResponse = evaluator.evaluate(evalRequest);

        Assertions.assertTrue(evalResponse.isPass());
    }

    @Test
    void retrievalAugmentationAdvisor() {
        var question = "Can Spring AI stream the LLM's response?";
        var response = chatController.chat_RetrievalAugmentationAdvisor(question);

        var evaluator = FactCheckingEvaluator.builder(minicheckChatClientBuilder()).build();

        // Get List<Document> retrieved by RetrievalAugmentationAdvisor
        var docs = (List<Document>)response.getMetadata().get(RetrievalAugmentationAdvisor.DOCUMENT_CONTEXT);
        Assertions.assertEquals(4, docs.size());

        var evalRequest = new EvaluationRequest(docs,
                                                response.getResult().getOutput().getText());
        var evalResponse = evaluator.evaluate(evalRequest);

        Assertions.assertTrue(evalResponse.isPass());
    }



    private static ChatClient.@NonNull Builder minicheckChatClientBuilder() {
        OllamaApi ollamaApi = OllamaApi.builder().build();
        ChatModel chatModel = OllamaChatModel.builder()
                .ollamaApi(ollamaApi)
                .modelManagementOptions(ModelManagementOptions.builder()
                        .pullModelStrategy(PullModelStrategy.WHEN_MISSING)
                        .build())
                .defaultOptions(OllamaChatOptions.builder()
                        .model("bespoke-minicheck")
                        .temperature(0.0d)
                        .topP(1d)
                        .build())
                .build();
        var chatClientBuilder = ChatClient.builder(chatModel)
                .defaultAdvisors(SimpleLoggerAdvisor.builder().build());
        return chatClientBuilder;
    }
}
