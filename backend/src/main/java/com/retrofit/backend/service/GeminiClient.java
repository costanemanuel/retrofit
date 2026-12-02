package com.retrofit.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Vorbește cu Google Gemini. Răspunsul vine în bucăți ("streaming", endpoint-ul streamGenerateContent),
 * iar fiecare bucată e dată mai departe prin onDelta, ca să apară live în chat.
 * Încearcă modelele din "gemini.models" pe rând; dacă un model nu acceptă căutarea Google,
 * reîncearcă același model fără ea.
 */
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);
    private static final String URL =
            "https://generativelanguage.googleapis.com/v1beta/models/%s:streamGenerateContent?alt=sse";
    private static final String JSON_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent";

    /** O poză atașată (Base64). */
    public record Image(String mimeType, String base64) {}

    /** Un mesaj din conversație: role este "user" sau "model" (așa le numește Gemini). image poate fi null. */
    public record Turn(String role, String text, Image image) {
        public Turn(String role, String text) {
            this(role, text, null);
        }
    }

    private final RestTemplate restTemplate;
    private final ObjectMapper mapper = new ObjectMapper();
    private final String apiKey;
    private final List<String> models;
    private final boolean searchEnabled;

    public GeminiClient(RestTemplate restTemplate,
                        @Value("${gemini.api-key:}") String apiKey,
                        @Value("${gemini.models:gemini-flash-latest}") String models,
                        @Value("${gemini.search-enabled:true}") boolean searchEnabled) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.models = Arrays.stream(models.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        this.searchEnabled = searchEnabled;
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    /**
     * Generează răspunsul. Fiecare bucată nouă de text e trimisă la onDelta pe măsură ce sosește.
     * Întoarce textul complet, sau Optional.empty() dacă niciun model n-a răspuns.
     */
    public Optional<String> generate(String systemInstruction, List<Turn> conversation, Consumer<String> onDelta) {
        if (!isConfigured()) return Optional.empty();

        for (String model : models) {
            boolean[] variants = searchEnabled ? new boolean[]{true, false} : new boolean[]{false};
            for (boolean withSearch : variants) {
                StringBuilder text = new StringBuilder();
                Set<String> sources = new LinkedHashSet<>();
                long start = System.currentTimeMillis();
                try {
                    stream(model, buildRequest(systemInstruction, conversation, withSearch), text, sources, onDelta);
                } catch (Exception e) {
                    log.warn("Gemini {} (search={}) failed: {}", model, withSearch, e.getMessage());
                    // A început deja să scrie: păstrăm ce avem, nu mai încercăm alt model
                    if (text.length() > 0) return Optional.of(withSources(text.toString().trim(), sources, onDelta));
                    continue;
                }
                if (text.length() > 0) {
                    log.info("Gemini {} (search={}) answered in {} ms", model, withSearch, System.currentTimeMillis() - start);
                    return Optional.of(withSources(text.toString().trim(), sources, onDelta));
                }
                log.warn("Gemini {} (search={}) returned no text", model, withSearch);
            }
        }
        return Optional.empty();
    }

    /**
     * Cerere fără streaming care trebuie să întoarcă JSON (responseMimeType = application/json).
     * Folosită de scanarea pieselor: o poză + instrucțiuni → un obiect JSON cu câmpurile piesei.
     * Temperatură mică, ca răspunsul să fie cât mai "sigur", nu creativ.
     */
    public Optional<JsonNode> generateJson(String instruction, Image image) {
        if (!isConfigured()) return Optional.empty();

        ObjectNode root = mapper.createObjectNode();
        ArrayNode parts = root.putArray("contents").addObject().put("role", "user").putArray("parts");
        if (image != null) { // fără poză = cerere doar cu text (ex. sfatul de la "Should I buy it?")
            ObjectNode inline = parts.addObject().putObject("inline_data");
            inline.put("mime_type", image.mimeType());
            inline.put("data", image.base64());
        }
        parts.addObject().put("text", instruction);
        ObjectNode config = root.putObject("generationConfig");
        config.put("temperature", 0.2);
        config.put("maxOutputTokens", 2048);
        config.put("responseMimeType", "application/json");
        String plainBody = root.toString();
        // Viteză: modelele noi "gândesc" înainte să răspundă (secunde în plus). Pentru recunoașterea unei piese
        // și pentru un sfat scurt nu e nevoie, așa că cerem gândire minimă. Dacă un model nu acceptă opțiunea,
        // reîncercăm același model fără ea.
        config.putObject("thinkingConfig").put("thinkingLevel", "minimal");
        String fastBody = root.toString();

        for (String model : models) {
            long start = System.currentTimeMillis();
            try {
                String raw;
                try {
                    raw = postJson(model, fastBody);
                } catch (HttpClientErrorException e) {
                    // Doar 400 = modelul nu știe de thinkingLevel. La 429 (limita gratuită depășită) nu mai trimitem
                    // aceeași cerere încă o dată — ar consuma degeaba din limită; trecem la următorul model.
                    if (e.getStatusCode().value() != 400) throw e;
                    log.info("Gemini {} (json) rejected thinkingLevel, retrying without it", model);
                    raw = postJson(model, plainBody);
                }
                StringBuilder text = new StringBuilder();
                for (JsonNode part : mapper.readTree(raw).path("candidates").path(0).path("content").path("parts")) {
                    if (!part.path("thought").asBoolean(false)) text.append(part.path("text").asText(""));
                }
                String json = text.toString().trim();
                if (json.startsWith("```")) json = json.replaceAll("^```(json)?", "").replaceAll("```$", "").trim();
                if (!json.isEmpty()) {
                    log.info("Gemini {} (json) answered in {} ms", model, System.currentTimeMillis() - start);
                    return Optional.of(mapper.readTree(json));
                }
                log.warn("Gemini {} (json) returned no text", model);
            } catch (Exception e) {
                log.warn("Gemini {} (json) failed: {}", model, e.getMessage());
            }
        }
        return Optional.empty();
    }

    private String postJson(String model, String body) {
        return restTemplate.execute(URI.create(String.format(JSON_URL, model)), HttpMethod.POST,
                request -> {
                    request.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                    request.getHeaders().set("x-goog-api-key", apiKey);
                    request.getBody().write(body.getBytes(StandardCharsets.UTF_8));
                },
                response -> new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8));
    }

    /** Citește răspunsul linie cu linie: fiecare linie "data: {...}" conține o bucată de text. */
    private void stream(String model, String body, StringBuilder text, Set<String> sources, Consumer<String> onDelta) {
        restTemplate.execute(URI.create(String.format(URL, model)), HttpMethod.POST,
                request -> {
                    request.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                    request.getHeaders().set("x-goog-api-key", apiKey);
                    request.getBody().write(body.getBytes(StandardCharsets.UTF_8));
                },
                response -> {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(response.getBody(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            if (!line.startsWith("data:")) continue;
                            JsonNode chunk = mapper.readTree(line.substring(5).trim());
                            JsonNode candidate = chunk.path("candidates").path(0);
                            for (JsonNode part : candidate.path("content").path("parts")) {
                                if (part.path("thought").asBoolean(false)) continue;
                                String delta = part.path("text").asText("");
                                if (!delta.isEmpty()) {
                                    text.append(delta);
                                    onDelta.accept(delta);
                                }
                            }
                            for (JsonNode source : candidate.path("groundingMetadata").path("groundingChunks")) {
                                String title = source.path("web").path("title").asText("");
                                if (!title.isBlank()) sources.add(title);
                            }
                        }
                    }
                    return null;
                });
    }

    /** Dacă AI-ul a căutat pe Google, adăugăm la final de unde a luat informația. */
    private static String withSources(String text, Set<String> sources, Consumer<String> onDelta) {
        if (sources.isEmpty()) return text;
        String footer = "\n\n*Sources: " + String.join(", ", sources.stream().limit(4).toList()) + "*";
        onDelta.accept(footer);
        return text + footer;
    }

    String buildRequest(String systemInstruction, List<Turn> conversation, boolean withSearch) {
        ObjectNode root = mapper.createObjectNode();
        root.putObject("system_instruction").putArray("parts").addObject().put("text", systemInstruction);

        ArrayNode contents = root.putArray("contents");
        for (Turn turn : conversation) {
            ObjectNode c = contents.addObject();
            c.put("role", turn.role());
            ArrayNode parts = c.putArray("parts");
            if (turn.image() != null) {
                ObjectNode inline = parts.addObject().putObject("inline_data");
                inline.put("mime_type", turn.image().mimeType());
                inline.put("data", turn.image().base64());
            }
            parts.addObject().put("text", turn.text());
        }

        if (withSearch) {
            root.putArray("tools").addObject().putObject("google_search");
        }

        ObjectNode config = root.putObject("generationConfig");
        config.put("temperature", 0.7);
        config.put("maxOutputTokens", 4096);
        return root.toString();
    }
}
