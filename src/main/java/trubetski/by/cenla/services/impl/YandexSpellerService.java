package trubetski.by.cenla.services.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
@Slf4j
public class YandexSpellerService {
    @Value("${yandex.speller.api-url}")
    private String API_URL;
    private static final int CHUNK_SIZE = 10000;
    private static final int IGNORE_DIGITS = 2;
    private static final int IGNORE_URLS = 4;

    private final RestTemplate restTemplate = new RestTemplate();

    private static final Pattern DIGIT_PATTERN = Pattern.compile("\\d");
    private static final Pattern URL_PATTERN = Pattern.compile("(?i)(https?://|www\\.)\\S+");

    public String correctText(String originalText, String lang) {
        int options = 0;
        if (DIGIT_PATTERN.matcher(originalText).find()) {
            options += IGNORE_DIGITS;
        }
        if (URL_PATTERN.matcher(originalText).find()) {
            options += IGNORE_URLS;
        }

        List<String> chunks = splitTextIntoChunks(originalText, CHUNK_SIZE);
        StringBuilder correctedText = new StringBuilder();

        for (String chunk : chunks) {
            try {
                String correctedChunk = callYandexApi(chunk, lang, options);
                correctedText.append(correctedChunk);
            } catch (RestClientException ex) {
                log.error("Yandex API error: {}", ex.getMessage(), ex);
                throw new RuntimeException("Error from Yandex API: " + ex.getMessage());
            }
        }
        return correctedText.toString();
    }

    private List<String> splitTextIntoChunks(String originalText, int maxSize) {
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < originalText.length()) {
            int end = Math.min(start + maxSize, originalText.length());
            if (end < originalText.length() && !Character.isWhitespace(originalText.charAt(end))) {
                int lastSpace = originalText.lastIndexOf(' ', end);
                if (lastSpace > start) {
                    end = lastSpace + 1;
                }
            }
            chunks.add(originalText.substring(start, end));
            start = end;
        }
        return chunks;
    }

    private String callYandexApi(String text, String lang, int options) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("text", text);
        map.add("lang", lang);
        map.add("options", String.valueOf(options));
        map.add("format", "plain");

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(API_URL, request, String.class);

        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            return text;
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            List<List<SpellError>> result = mapper.readValue(response.getBody(),
                    new TypeReference<>() {
                    });

            if (!result.isEmpty() && !result.get(0).isEmpty()) {
                return applyCorrections(text, result.get(0));
            }
            return text;
        } catch (Exception e) {
            log.warn("Cannot parse Yandex response: {}", response.getBody(), e);
            return text;
        }
    }

    private String applyCorrections(String text, List<SpellError> errors) {
        StringBuilder sb = new StringBuilder(text);
        int offset = 0;
        for (SpellError error : errors) {
            if (!error.s.isEmpty()) {
                String replacement = error.s.get(0);
                sb.replace(error.pos + offset, error.pos + offset + error.len, replacement);
                offset += replacement.length() - error.len;
            }
        }
        return sb.toString();
    }

    private static class SpellError {
        public int code;
        public int pos;
        public int row;
        public int col;
        public int len;
        public String word;
        public List<String> s;
    }
}
