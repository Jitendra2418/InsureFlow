package com.insureflow.api.controller;

import com.insureflow.api.service.CustomerAiAssistant;
import com.insureflow.api.support.Auth;
import com.insureflow.api.support.Db;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import static com.insureflow.api.support.Http.*;
import static com.insureflow.api.support.Js.*;

@RestController
public class CustomerAiController {
    private final Db db;
    private final CustomerAiAssistant assistant;

    public CustomerAiController(Db db, CustomerAiAssistant assistant) {
        this.db = db;
        this.assistant = assistant;
    }

    @PostMapping("/api/customer/ai/chat")
    public ResponseEntity<Object> chat(HttpServletRequest req, @RequestBody(required = false) String raw) {
        Object user = Auth.user(req);
        if (!"CUSTOMER".equals(prop(user, "role"))) {
            return error(403, "InsureFlow AI is available only in the customer portal.");
        }

        Object body = parseBody(raw);
        String question = trim(prop(body, "message"), "message");
        if (question.isBlank()) return error(400, "Please enter a question for InsureFlow AI.");
        if (question.length() > 2000) return error(400, "Please keep your question under 2,000 characters.");

        try {
            List<Map<String, Object>> policies = db.query("""
                    SELECT p.policy_number AS "policyNumber",
                           p.status,
                           p.cover_amount AS "coverAmount",
                           p.monthly_premium AS "monthlyPremium",
                           p.effective_date AS "effectiveDate",
                           pr.name AS "productName"
                    FROM policies p
                    JOIN products pr ON p.product_id = pr.id
                    WHERE p.user_id = $1
                    ORDER BY p.created_at DESC
                    """, Auth.id(user));
            return ok(obj("reply", assistant.answer(question, policies)));
        } catch (RuntimeException e) {
            return dbFail("InsureFlow AI could not answer:", e);
        }
    }
}
