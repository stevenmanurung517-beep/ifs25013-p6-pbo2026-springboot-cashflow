package org.delcom.ifs25013springbootcashflow.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25013springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25013springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25013springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25013springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OpenAiFinanceServiceTest {

    private HttpServer server;
    private String serverUrl;
    private String mockResponseBody;
    private int mockResponseCode;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/chat/completions", exchange -> {
            byte[] bytes = mockResponseBody != null ? mockResponseBody.getBytes(StandardCharsets.UTF_8) : new byte[0];
            exchange.sendResponseHeaders(mockResponseCode, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        serverUrl = "http://localhost:" + server.getAddress().getPort();
        mockResponseCode = 200;
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    /** Membungkus teks konten menjadi respon chat-completions yang valid. */
    private static String wrap(String content) {
        return new ObjectMapper().writeValueAsString(
                Map.of("choices", List.of(Map.of("message", Map.of("content", content)))));
    }

    private OpenAiFinanceService service() {
        return new OpenAiFinanceService(serverUrl, "valid-key", "test-model");
    }

    @Test
    void generatesTransactionsSuccessfully() throws Exception {
        mockResponseBody = wrap("[{\"description\": \"Gaji bulanan\", \"amount\": 5000000, \"type\": \"INCOME\"},"
                + "{\"description\": \"Makan siang\", \"amount\": \"25000\", \"type\": \"expense\"}]");

        List<AiGeneratedTransaction> result = service().generateTransactions("Gaji 5 juta, makan 25 ribu");

        assertEquals(2, result.size());
        assertEquals("Gaji bulanan", result.get(0).description());
        assertEquals(5_000_000L, result.get(0).amount());
        assertEquals(TransactionType.INCOME, result.get(0).type());
        assertEquals(25_000L, result.get(1).amount());
        assertEquals(TransactionType.EXPENSE, result.get(1).type());
    }

    @Test
    void roundsDecimalAmounts() throws Exception {
        mockResponseBody = wrap("[{\"description\": \"Kopi\", \"amount\": 1500.6, \"type\": \"EXPENSE\"}]");

        List<AiGeneratedTransaction> result = service().generateTransactions("kopi");

        assertEquals(1_501L, result.get(0).amount());
    }

    @Test
    void skipsInvalidItems() throws Exception {
        mockResponseBody = wrap("[{\"description\": \"Valid\", \"amount\": 10, \"type\": \"INCOME\"},"
                + "{}, {\"description\": \"A\", \"amount\": 10},"
                + "{\"description\": \"TanpaJumlah\", \"type\": \"INCOME\"},"
                + "{\"description\": \"   \", \"amount\": 10, \"type\": \"INCOME\"},"
                + "{\"description\": \"TipeSalah\", \"amount\": 10, \"type\": \"LAINNYA\"},"
                + "{\"description\": \"Nol\", \"amount\": 0, \"type\": \"INCOME\"},"
                + "{\"description\": \"Negatif\", \"amount\": -5, \"type\": \"INCOME\"},"
                + "{\"description\": \"Bukan angka\", \"amount\": \"abc\", \"type\": \"INCOME\"},"
                + "{\"description\": \"Terlalu besar\", \"amount\": 1e30, \"type\": \"INCOME\"}]");

        List<AiGeneratedTransaction> result = service().generateTransactions("x");

        assertEquals(1, result.size());
        assertEquals("Valid", result.get(0).description());
    }

    @Test
    void handlesMarkdownCodeFencesAndFallbackModel() throws Exception {
        mockResponseBody = wrap("```json\n[{\"description\": \"Bonus\", \"amount\": 100, \"type\": \"INCOME\"}]\n```");

        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl + "/", "valid-key", "   ");
        List<AiGeneratedTransaction> result = service.generateTransactions("bonus");

        assertEquals(1, result.size());
        assertEquals("Bonus", result.get(0).description());
    }

    @Test
    void handlesCodeFenceWithoutNewlineAndWithOrWithoutClosingFence() throws Exception {
        mockResponseBody = wrap("```[{\"description\": \"Inline\", \"amount\": 1, \"type\": \"INCOME\"}]");
        assertEquals(1, service().generateTransactions("x").size());

        mockResponseBody = wrap("```[{\"description\": \"Inline 2\", \"amount\": 1, \"type\": \"INCOME\"}]```");
        assertEquals(1, service().generateTransactions("x").size());
    }

    @Test
    void handlesEndpointAlreadyEndingWithChatCompletionsAndNullModel() throws Exception {
        mockResponseBody = wrap("[{\"description\": \"A\", \"amount\": 1, \"type\": \"INCOME\"}]");

        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl + "/chat/completions", "valid-key", null);

        assertEquals(1, service.generateTransactions("x").size());
    }

    @Test
    void rejectsInvalidInputs() {
        OpenAiFinanceService service = new OpenAiFinanceService("http://localhost", "valid-key", "model");
        assertThrows(ValidationException.class, () -> service.generateTransactions(null));
        assertThrows(ValidationException.class, () -> service.generateTransactions("   "));

        OpenAiFinanceService nullEndpoint = new OpenAiFinanceService(null, "valid-key", "model");
        assertThrows(ValidationException.class, () -> nullEndpoint.generateTransactions("Prompt"));

        OpenAiFinanceService blankEndpoint = new OpenAiFinanceService("   ", "valid-key", "model");
        assertThrows(ValidationException.class, () -> blankEndpoint.generateTransactions("Prompt"));

        OpenAiFinanceService nullKey = new OpenAiFinanceService("http://localhost", null, "model");
        assertThrows(ValidationException.class, () -> nullKey.generateTransactions("Prompt"));

        OpenAiFinanceService blankKey = new OpenAiFinanceService("http://localhost", "   ", "model");
        assertThrows(ValidationException.class, () -> blankKey.generateTransactions("Prompt"));
    }

    @Test
    void throwsOnHttpError() {
        mockResponseCode = 500;
        mockResponseBody = "Internal Server Error";

        DomainException ex = assertThrows(DomainException.class, () -> service().generateTransactions("x"));

        assertNotNull(ex.getMessage());
    }

    @Test
    void throwsOnMissingChoicesOrEmptyContent() {
        OpenAiFinanceService service = service();

        mockResponseBody = "{}";
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));

        mockResponseBody = "{\"choices\": []}";
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));

        mockResponseBody = "{\"choices\": [{}]}";
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));

        mockResponseBody = "{\"choices\": [{\"message\": {}}]}";
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));
    }

    @Test
    void throwsWhenContentIsNotJsonArrayOrHasNoValidItems() {
        OpenAiFinanceService service = service();

        mockResponseBody = wrap("{\"single\": 1}");
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));

        mockResponseBody = wrap("[{\"description\": \"\", \"amount\": 1, \"type\": \"INCOME\"}]");
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));

        mockResponseBody = wrap("invalid json syntax");
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));
    }

    @Test
    void handlesHttpClientExceptions() throws Exception {
        HttpClient mockClient = mock(HttpClient.class);
        when(mockClient.send(any(HttpRequest.class), any()))
                .thenThrow(new IOException("Connection refused"));

        OpenAiFinanceService service =
                new OpenAiFinanceService("http://localhost:1234", "key", "model", mockClient, new ObjectMapper());
        assertThrows(DomainException.class, () -> service.generateTransactions("Prompt"));

        when(mockClient.send(any(HttpRequest.class), any()))
                .thenThrow(new InterruptedException("Interrupted"));
        assertThrows(DomainException.class, () -> service.generateTransactions("Prompt"));
        Thread.interrupted();
    }

    @Test
    void handlesSerializationError() {
        ObjectMapper mockMapper = mock(ObjectMapper.class);
        when(mockMapper.writeValueAsString(any())).thenThrow(new RuntimeException("Serialization failure"));

        OpenAiFinanceService service = new OpenAiFinanceService(
                "http://localhost:1234", "key", "model", HttpClient.newHttpClient(), mockMapper);

        assertThrows(DomainException.class, () -> service.generateTransactions("Prompt"));
    }
}