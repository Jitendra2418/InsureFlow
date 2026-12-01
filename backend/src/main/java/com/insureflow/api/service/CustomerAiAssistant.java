package com.insureflow.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.insureflow.api.support.Env;
import com.insureflow.api.support.Js;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.Duration;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.insureflow.api.support.Js.obj;

/** Customer-facing InsureFlow assistant. The Gemini key remains server-side. */
@Service
public class CustomerAiAssistant {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();
    private static final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/";

    public String answer(String question, List<Map<String, Object>> policies) {
        String apiKey = Env.raw("GEMINI_CUSTOMER_BOT_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_CUSTOMER_BOT_API_KEY is not configured.");
        }

        String model = Env.get("GEMINI_CUSTOMER_BOT_MODEL", "gemini-3.8-flash");
        String[] models = {
                model,
                "gemini-2.5-flash-lite"
        };
        String prompt = buildPrompt(question, policies);
        Map<String, Object> body = obj(
                "contents", List.of(obj("role", "user", "parts", List.of(obj("text", prompt)))),
                "generationConfig", obj("temperature", 0.2, "maxOutputTokens", 700));

        try {
            String lastError = "unknown error";
            for (String candidateModel : models) {
                try {
                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(API_URL + candidateModel + ":generateContent"))
                            .timeout(Duration.ofSeconds(8))
                            .header("x-goog-api-key", apiKey)
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(Js.stringify(body)))
                            .build();
                    HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
                    if (response.statusCode() >= 200 && response.statusCode() < 300) {
                        JsonNode root = Js.MAPPER.readTree(response.body());
                        String text = root.at("/candidates/0/content/parts/0/text").asText("").trim();
                        if (!text.isBlank()) return text;
                        throw new IllegalStateException("The InsureFlow AI assistant returned an empty response.");
                    }
                    lastError = "HTTP " + response.statusCode() + " from " + candidateModel;
                } catch (java.net.http.HttpTimeoutException | java.net.ConnectException e) {
                    lastError = "timeout from " + candidateModel;
                }
            }
            // Gemini can be temporarily unavailable even when the key and model are valid.
            // Return a controlled InsureFlow-only answer so the customer is not blocked.
            return fallbackAnswer(question, policies);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("InsureFlow AI request was interrupted.", e);
        } catch (Exception e) {
            if (e instanceof IllegalStateException ise) throw ise;
            throw new IllegalStateException("Unable to read the InsureFlow AI response.", e);
        }
    }

    private String fallbackAnswer(String question, List<Map<String, Object>> policies) {
        String q = question.toLowerCase();
        if (!(q.contains("insure") || q.contains("policy") || q.contains("ad&d") || q.contains("ad and d")
                || q.contains("enroll") || q.contains("premium") || q.contains("claim") || q.contains("cover")
                || q.contains("benefit") || q.contains("beneficiar"))) {
            return "I can only help with InsureFlow insurance and your policy.";
        }

        String cover = policies.isEmpty() ? "your selected principal sum" : "$" + policies.get(0).get("coverAmount");
        // Evaluate coverage questions before enrollment wording. Customers often ask
        // "if I enroll ... and later lose ..." in one sentence.
        boolean oneHand = q.contains("one hand") || q.contains("one foot") || q.contains("one eye");
        boolean thumbIndex = q.contains("thumb") && (q.contains("index") || q.contains("finger"));
        boolean fullBenefit = q.contains("both hands") || q.contains("both feet") || q.contains("both eyes")
                || q.contains("loss of life") || q.contains("death") || q.contains("speech") || q.contains("hearing");
        if (oneHand || thumbIndex || fullBenefit || q.contains("benefit") || q.contains("payout") || q.contains("how much cover")) {
            double principal = extractAmount(question);
            if (Double.isNaN(principal) && !policies.isEmpty()) principal = toNumber(policies.get(0).get("coverAmount"));
            String principalText = Double.isNaN(principal) ? "your selected principal sum" : money(principal);
            double percentage = thumbIndex ? 0.25 : (oneHand ? 0.50 : 1.00);
            String benefit = thumbIndex ? "25% for loss of the thumb and index finger of the same hand"
                    : oneHand ? "50% for loss of one hand, one foot, or the entire sight in one eye"
                    : "100% for the covered full-loss conditions";
            String amountText = Double.isNaN(principal) ? "the exact payout depends on your selected principal sum"
                    : money(principal * percentage);
            return "Under InsureFlow AD&D, " + benefit + ". For a principal sum of " + principalText
                    + ", the scheduled benefit would be " + amountText
                    + ". The final claim decision is made by InsureFlow operations after reviewing the submitted evidence.";
        }
        if (q.contains("claim")) {
            return "To make an InsureFlow AD&D claim, open the active policy and choose Claim Insurance. Enter the incident details, choose the incident category, upload supported medical or official accident documents, and submit. The InsureFlow operations team reviews the claim and decides whether it is approved or rejected.";
        }
        if (q.contains("premium") || q.contains("pay")) {
            return "Your AD&D monthly premium is shown on your policy card and depends on the selected principal sum. Billing records and payment status are managed by InsureFlow. Your current policy principal sum is " + cover + ".";
        }
        if (q.contains("enroll") || q.contains("join") || q.contains("register")) {
            return "InsureFlow currently offers Accidental Death & Dismemberment (AD&D). To enroll, use the campaign code and spoken key provided by InsureFlow, select your principal sum, enter your address and beneficiaries, then review and authorize the policy. The other two planned policies are still to come.";
        }
        return "InsureFlow currently offers AD&D coverage for accidental death and qualifying dismemberment. Your policy details, principal sum, premium, beneficiaries, and claim status are available on your customer dashboard. The other two policies are still to come.";
    }

    private static double extractAmount(String question) {
        Matcher matcher = Pattern.compile("(?<!\\d)(?:\\$\\s*)?([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{4,})(?:\\.\\d+)?").matcher(question);
        if (!matcher.find()) return Double.NaN;
        try { return Double.parseDouble(matcher.group(1).replace(",", "")); }
        catch (NumberFormatException ignored) { return Double.NaN; }
    }

    private static double toNumber(Object value) {
        try { return Double.parseDouble(String.valueOf(value)); }
        catch (NumberFormatException ignored) { return Double.NaN; }
    }

    private static String money(double value) {
        return String.format("$%,.0f", value);
    }

    private String buildPrompt(String question, List<Map<String, Object>> policies) {
        StringBuilder policyContext = new StringBuilder();
        if (policies.isEmpty()) {
            policyContext.append("The customer has no enrolled policies currently visible.\n");
        } else {
            for (Map<String, Object> policy : policies) {
                policyContext.append("- Policy ").append(policy.get("policyNumber"))
                        .append(" | Product: ").append(policy.get("productName"))
                        .append(" | Status: ").append(policy.get("status"))
                        .append(" | Principal sum: $").append(policy.get("coverAmount"))
                        .append(" | Monthly premium: $").append(policy.get("monthlyPremium"))
                        .append(" | Effective date: ").append(policy.get("effectiveDate"))
                        .append("\n");
            }
        }

        return """
                You are Iflow AI, the customer support assistant for InsureFlow insurance.
                Answer only questions about InsureFlow, its enrollment process, customer policies,
                AD&D coverage, premiums, claims, beneficiaries, and policy servicing.
                Never answer general knowledge, coding, medical diagnosis, legal, financial,
                political, or unrelated questions. For unrelated questions, say:
                "I can only help with InsureFlow insurance and your policy."

                Use only the authoritative context below. Do not invent policy terms, benefits,
                dates, prices, or availability. Do not make claim approval decisions or promise
                claim outcomes. Explain that claim decisions are made by InsureFlow operations.
                The only currently active product is Accidental Death & Dismemberment (AD&D).
                The other two planned products are not available yet; say they are still to come
                and do not invent their names or details.

                AD&D payout schedule is a percentage of the customer's principal sum:
                100%% - Accidental Loss of Life
                100%% - Loss of Both Hands or Both Feet
                100%% - Loss of Entire Sight in Both Eyes
                100%% - Complete Loss of Speech and Hearing
                50%% - Loss of One Hand or One Foot
                50%% - Loss of Entire Sight in One Eye
                25%% - Loss of Thumb & Index Finger of Same Hand
                Calculate example amounts only from the principal sum supplied in context.

                Customer policy context:
                %s

                Customer question:
                %s

                Respond in a concise, friendly way. If the question is ambiguous, ask one
                clarifying question. Mention when the customer should contact InsureFlow support.
                """.formatted(policyContext, question.trim());
    }
}
