package com.insureflow.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.insureflow.api.support.Env;
import com.insureflow.api.support.Js;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.insureflow.api.support.Js.*;

/** Calls Gemini from the backend. The API key is never exposed to the browser. */
@Service
public class GeminiDocumentAnalyzer {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private final ClaimDocumentStorage storage;

    public GeminiDocumentAnalyzer(ClaimDocumentStorage storage) { this.storage = storage; }

    public Map<String, Object> analyze(String s3Key, String contentType, String claimContext) {
        String apiKey = Env.raw("GEMINI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) throw new IllegalStateException("GEMINI_API_KEY is not configured.");
        String model = Env.get("GEMINI_MODEL", "gemini-3.8-flash");
        String prompt = """
                You are an insurance claims document extraction assistant. Analyze the attached claim document.
                Return only JSON matching the requested schema. Do not make a final approval decision.
                Extract only evidence visible in the document. If the document does not support a benefit, use NO_MATCH.
                The confidence value must mean confidence that the document supports the selected covered benefit,
                not confidence that you identified the document type. Use a very low confidence for NO_MATCH.
                The policy cover amount and claim context are supplied for context only.
                Claim context: %s
                Benefit codes:
                LOSS_OF_LIFE = Accidental Loss of Life, 100%%
                BOTH_HANDS_FEET = Loss of Both Hands or Both Feet, 100%%
                BOTH_EYES = Loss of Entire Sight in Both Eyes, 100%%
                SPEECH_AND_HEARING = Complete Loss of Speech and Hearing, 100%%
                ONE_HAND_OR_FOOT = Loss of One Hand or One Foot, 50%%
                ONE_EYE = Loss of Entire Sight in One Eye, 50%%
                THUMB_AND_INDEX = Loss of Thumb and Index Finger of Same Hand, 25%%
                NO_MATCH = No supported benefit clearly evidenced
                """.formatted(claimContext);

        Map<String, Object> inlineData = obj("mimeType", contentType, "data",
                Base64.getEncoder().encodeToString(storage.downloadBytes(s3Key)));
        Map<String, Object> schema = obj(
                "type", "OBJECT",
                "properties", obj(
                        "summary", obj("type", "STRING"),
                        "benefitCode", obj("type", "STRING"),
                        "evidence", obj("type", "STRING"),
                        "confidence", obj("type", "NUMBER"),
                        "needsManualReview", obj("type", "BOOLEAN")),
                "required", java.util.List.of("summary", "benefitCode", "evidence", "confidence", "needsManualReview"));
        Map<String, Object> generationConfig = obj(
                "temperature", 0.1,
                "responseMimeType", "application/json",
                "responseSchema", schema);
        Map<String, Object> body = obj(
                "contents", java.util.List.of(obj("role", "user", "parts", java.util.List.of(
                        obj("text", prompt), obj("inlineData", inlineData)))),
                "generationConfig", generationConfig);

        try {
            String[] models = model.equals("gemini-3.1-flash-lite")
                    ? new String[]{model}
                    : new String[]{model, "gemini-3.1-flash-lite"};
            String lastError = "unknown error";
            for (String candidateModel : models) {
                for (int attempt = 0; attempt < 3; attempt++) {
                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + candidateModel + ":generateContent"))
                            .header("x-goog-api-key", apiKey)
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(Js.stringify(body)))
                            .build();
                    HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
                    if (response.statusCode() >= 200 && response.statusCode() < 300) {
                        JsonNode root = Js.MAPPER.readTree(response.body());
                        String text = root.at("/candidates/0/content/parts/0/text").asText("");
                        if (text.isBlank()) throw new IllegalStateException("Gemini returned an empty analysis.");
                        return Js.MAPPER.readValue(text, LinkedHashMap.class);
                    }
                    lastError = "HTTP " + response.statusCode() + " from " + candidateModel;
                    if ((response.statusCode() == 429 || response.statusCode() == 503) && attempt < 2) {
                        Thread.sleep(1200L * (attempt + 1));
                        continue;
                    }
                    break;
                }
            }
            throw new IllegalStateException("Gemini analysis failed after retries (" + lastError + "). Please try again shortly.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Gemini analysis was interrupted.", e);
        } catch (Exception e) {
            if (e instanceof IllegalStateException ise) throw ise;
            throw new IllegalStateException("Unable to parse Gemini analysis response.", e);
        }
    }
}
