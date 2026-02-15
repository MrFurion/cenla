package trubetski.by.cenla.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import trubetski.by.cenla.services.impl.YandexSpellerService;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class YandexSpellerServicesTest {
    @InjectMocks
    private YandexSpellerService service;

    @Mock
    private RestTemplate restTemplateMock;

    @BeforeEach
    void setUp() throws Exception {
        service = new YandexSpellerService();

        Field rtField = YandexSpellerService.class.getDeclaredField("restTemplate");
        rtField.setAccessible(true);
        rtField.set(service, restTemplateMock);

        Field urlField = YandexSpellerService.class.getDeclaredField("API_URL");
        urlField.setAccessible(true);
        urlField.set(service, "http://localhost:9876/mock-speller");
    }

    @Test
    void shouldReturnOriginalTextWhenNoErrors() throws Exception {
        String original = "привет как дела";
        mockYandexResponse(200, "[[ ]]");

        String result = service.correctText(original, "ru");

        assertThat(result).isEqualTo(original);
    }

    @Test
    void shouldApplyFirstSuggestedCorrection(){
        String original = "привет как дилa";

        // Симулируем ответ Яндекса
        String json = """
                [[
                    {
                        "code": 3,
                        "pos": 11,
                        "len": 4,
                        "word": "дилa",
                        "s": ["дела"]
                    }
                ]]""";

        mockYandexResponse(200, json);

        String result = service.correctText(original, "ru");

        assertThat(result).isEqualTo("привет как дела");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "цена 1500 рублей",
            "заказ №12345",
            "ID: 987654"
    })
    void shouldSetIgnoreDigitsWhenTextContainsNumbers(String text) {
        mockYandexResponse(200, "[[]]");

        service.correctText(text, "ru");

        verify(restTemplateMock).postForEntity(
                anyString(),
                argThat((HttpEntity<?> req) -> {
                    @SuppressWarnings("unchecked")
                    MultiValueMap<String, String> body = (MultiValueMap<String, String>) req.getBody();
                    return "2".equals(body.getFirst("options"));
                }),
                eq(String.class)
        );
    }

    @Test
    void shouldSetIgnoreUrlsWhenTextContainsUrl() {
        String text = "смотри тут https://example.com круто";

        mockYandexResponse(200, "[[]]");

        service.correctText(text, "ru");

        verify(restTemplateMock).postForEntity(
                anyString(),
                argThat((HttpEntity<?> req) -> {
                    MultiValueMap<String, String> body = (MultiValueMap<String, String>) req.getBody();
                    return "4".equals(body.getFirst("options"));
                }),
                eq(String.class)
        );
    }

    @Test
    void shouldCombineOptionsWhenBothDigitsAndUrls() {
        String text = "цена 1500 https://site.com";

        mockYandexResponse(200, "[[]]");

        service.correctText(text, "ru");

        verify(restTemplateMock).postForEntity(
                anyString(),
                argThat((HttpEntity<?> req) -> {
                    MultiValueMap<String, String> body = (MultiValueMap<String, String>) req.getBody();
                    return "6".equals(body.getFirst("options"));
                }),
                eq(String.class)
        );
    }

    @Test
    void shouldReturnOriginalOnHttpError() {
        when(restTemplateMock.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(new ResponseEntity<>(HttpStatus.BAD_GATEWAY));

        String original = "привет как дела";
        String result = service.correctText(original, "ru");

        assertThat(result).isEqualTo(original);
    }

    @Test
    void shouldThrowRuntimeExceptionOnRestClientError() {
        when(restTemplateMock.postForEntity(anyString(), any(), eq(String.class)))
                .thenThrow(new RestClientException("Connection timeout"));

        assertThatThrownBy(() -> service.correctText("test", "ru"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Error from Yandex API")
                .hasMessageContaining("Connection timeout");
    }

    @Test
    @DisplayName("correctText → разбивает длинный текст на чанки")
    void shouldSplitLongTextIntoChunks() throws Exception {
        String longText = "а".repeat(15000) + " конец";

        mockYandexResponse(200, "[[]]");

        service.correctText(longText, "ru");

        verify(restTemplateMock, atLeast(2)).postForEntity(
                anyString(), any(), eq(String.class));
    }

    private void mockYandexResponse(int status, String body) {
        ResponseEntity<String> response = new ResponseEntity<>(body, HttpStatus.valueOf(status));
        when(restTemplateMock.postForEntity(
                anyString(),
                ArgumentMatchers.any(HttpEntity.class),
                eq(String.class)
        )).thenReturn(response);
    }
}
