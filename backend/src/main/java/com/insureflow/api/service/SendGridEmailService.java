package com.insureflow.api.service;

import com.insureflow.api.support.Env;
import com.insureflow.api.support.Js;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static com.insureflow.api.support.Js.obj;

/** Sends transactional email through SendGrid. The API key is never exposed to the browser. */
@Service
public class SendGridEmailService {
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public void sendClaimInvoice(Map<String, Object> claim, String invoiceNumber,
                                 double settlementAmount, String reviewedAt) {
        String apiKey = Env.raw("SENDGRID_API_KEY");
        String fromEmail = Env.get("SENDGRID_FROM_EMAIL", "");
        String fromName = Env.get("SENDGRID_FROM_NAME", "InsureFlow Claims");
        String recipientEmail = str(claim.get("email"));
        String recipientName = str(claim.get("first_name")) + " " + str(claim.get("last_name"));
        if (apiKey == null || apiKey.isBlank()) throw new IllegalStateException("SENDGRID_API_KEY is not configured.");
        if (fromEmail.isBlank()) throw new IllegalStateException("SENDGRID_FROM_EMAIL is not configured.");
        if (recipientEmail.isBlank()) throw new IllegalStateException("Customer email address is missing.");

        String claimNumber = str(claim.get("claim_number"));
        String policyNumber = str(claim.get("policy_number"));
        String productName = str(claim.get("product_name"));
        String incidentType = str(claim.get("incident_type"));
        String notes = str(or(claim.get("reviewer_notes"), "Claim approved by Claims Administrator"));
        String amount = String.format("$%,.2f", settlementAmount);
        String subject = "InsureFlow claim settlement invoice " + invoiceNumber;
        String plainText = "Dear " + recipientName + ",\n\nYour insurance claim has been approved.\n\n"
                + "Invoice: " + invoiceNumber + "\nClaim: " + claimNumber + "\nPolicy: " + policyNumber + "\n"
                + "Product: " + productName + "\nApproved payout: " + amount + "\nReviewed: " + reviewedAt
                + "\n\nAdjudication note: " + notes + "\n\nRegards,\nInsureFlow Claims Team";
        String html = "<div style=\"font-family:Arial,sans-serif;color:#2e3523;max-width:680px;margin:auto\">"
                + "<h2 style=\"color:#5a6644\">InsureFlow Claim Settlement Invoice</h2>"
                + "<p>Dear <strong>" + esc(recipientName) + "</strong>,</p>"
                + "<p>Your insurance claim has been approved. Your settlement details are below.</p>"
                + "<table style=\"border-collapse:collapse;width:100%;font-size:14px\">"
                + row("Invoice number", invoiceNumber) + row("Claim number", claimNumber)
                + row("Policy number", policyNumber) + row("Product", productName)
                + row("Incident", incidentType) + row("Approved payout", amount)
                + row("Reviewed on", reviewedAt) + "</table>"
                + "<p><strong>Adjudication note:</strong> " + esc(notes) + "</p>"
                + "<p style=\"color:#68705a\">Regards,<br>InsureFlow Claims Team</p></div>";

        Map<String, Object> payload = obj(
                "personalizations", List.of(obj("to", List.of(obj("email", recipientEmail, "name", recipientName)))),
                "from", obj("email", fromEmail, "name", fromName), "subject", subject,
                "content", List.of(obj("type", "text/plain", "value", plainText), obj("type", "text/html", "value", html)));
        try {
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create("https://api.sendgrid.com/v3/mail/send"))
                    .header("Authorization", "Bearer " + apiKey).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(Js.stringify(payload))).build();
            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 202) throw new IllegalStateException("SendGrid rejected the email with HTTP " + response.statusCode() + ".");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("SendGrid email was interrupted.", e);
        } catch (Exception e) {
            if (e instanceof IllegalStateException ise) throw ise;
            throw new IllegalStateException("Unable to send email through SendGrid.", e);
        }
    }

    public void sendPremiumReminder(Map<String, Object> record, String billingMonth) {
        String name = str(record.get("first_name")) + " " + str(record.get("last_name"));
        String policy = str(record.get("policy_number"));
        String amount = String.format("$%,.2f", Double.parseDouble(str(record.get("amount"))));
        String subject = "InsureFlow premium payment reminder - " + billingMonth;
        String plain = "Dear " + name + ",\n\nYour premium payment for " + billingMonth + " is due.\n\n"
                + "Policy: " + policy + "\nAmount due: " + amount + "\n\nPlease sign in to InsureFlow to complete your payment.\n\nInsureFlow Billing Team";
        String html = "<div style=\"font-family:Arial,sans-serif;color:#2e3523;max-width:680px;margin:auto\">"
                + "<h2 style=\"color:#5a6644\">Premium Payment Reminder</h2>"
                + "<p>Dear <strong>" + esc(name) + "</strong>,</p>"
                + "<p>Your premium payment for <strong>" + esc(billingMonth) + "</strong> is due.</p>"
                + "<table style=\"border-collapse:collapse;width:100%;font-size:14px\">"
                + row("Policy number", policy) + row("Billing month", billingMonth) + row("Amount due", amount)
                + "</table><p>Please sign in to InsureFlow to complete your payment.</p>"
                + "<p style=\"color:#68705a\">Regards,<br>InsureFlow Billing Team</p></div>";
        dispatch(str(record.get("email")), name, subject, plain, html);
    }

    public void sendPaidPremiumInvoice(Map<String, Object> record, String invoiceNumber,
                                       String billingMonth, String paidAt) {
        String name = str(record.get("first_name")) + " " + str(record.get("last_name"));
        String policy = str(record.get("policy_number"));
        String product = str(record.get("product_name"));
        String amount = String.format("$%,.2f", Double.parseDouble(str(record.get("amount"))));
        String subject = "InsureFlow paid premium invoice " + invoiceNumber;
        String plain = "Dear " + name + ",\n\nYour premium payment has been received.\n\nInvoice: " + invoiceNumber
                + "\nPolicy: " + policy + "\nProduct: " + product + "\nBilling month: " + billingMonth
                + "\nAmount paid: " + amount + "\nPayment date: " + paidAt + "\n\nInsureFlow Billing Team";
        String html = "<div style=\"font-family:Arial,sans-serif;color:#2e3523;max-width:680px;margin:auto\">"
                + "<h2 style=\"color:#5a6644\">Paid Premium Invoice</h2>"
                + "<p>Dear <strong>" + esc(name) + "</strong>,</p><p>Your premium payment has been received successfully.</p>"
                + "<table style=\"border-collapse:collapse;width:100%;font-size:14px\">"
                + row("Invoice number", invoiceNumber) + row("Policy number", policy) + row("Product", product)
                + row("Billing month", billingMonth) + row("Amount paid", amount) + row("Payment date", paidAt)
                + "</table><p style=\"color:#68705a\">Regards,<br>InsureFlow Billing Team</p></div>";
        dispatch(str(record.get("email")), name, subject, plain, html);
    }

    private void dispatch(String recipientEmail, String recipientName, String subject, String plainText, String html) {
        String apiKey = Env.raw("SENDGRID_API_KEY");
        String fromEmail = Env.get("SENDGRID_FROM_EMAIL", "");
        String fromName = Env.get("SENDGRID_FROM_NAME", "InsureFlow Claims");
        if (apiKey == null || apiKey.isBlank()) throw new IllegalStateException("SENDGRID_API_KEY is not configured.");
        if (fromEmail.isBlank()) throw new IllegalStateException("SENDGRID_FROM_EMAIL is not configured.");
        if (recipientEmail.isBlank()) throw new IllegalStateException("Customer email address is missing.");
        Map<String, Object> payload = obj(
                "personalizations", List.of(obj("to", List.of(obj("email", recipientEmail, "name", recipientName)))),
                "from", obj("email", fromEmail, "name", fromName), "subject", subject,
                "content", List.of(obj("type", "text/plain", "value", plainText), obj("type", "text/html", "value", html)));
        try {
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create("https://api.sendgrid.com/v3/mail/send"))
                    .header("Authorization", "Bearer " + apiKey).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(Js.stringify(payload))).build();
            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 202) throw new IllegalStateException("SendGrid rejected the email with HTTP " + response.statusCode() + ".");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("SendGrid email was interrupted.", e);
        } catch (Exception e) {
            if (e instanceof IllegalStateException ise) throw ise;
            throw new IllegalStateException("Unable to send email through SendGrid.", e);
        }
    }

    private static String row(String label, String value) {
        return "<tr><td style=\"padding:9px;border-bottom:1px solid #e5ded2;font-weight:bold\">" + esc(label)
                + "</td><td style=\"padding:9px;border-bottom:1px solid #e5ded2\">" + esc(value) + "</td></tr>";
    }
    private static String esc(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;"); }
    private static String str(Object value) { return value == null ? "" : String.valueOf(value); }
    private static Object or(Object value, Object fallback) { return value == null ? fallback : value; }
}
