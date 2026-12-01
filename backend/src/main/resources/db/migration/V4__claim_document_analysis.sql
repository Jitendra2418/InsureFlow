CREATE TABLE IF NOT EXISTS claim_document_analyses (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    claim_id UUID NOT NULL REFERENCES claims(id) ON DELETE CASCADE,
    document_id UUID NOT NULL UNIQUE REFERENCES claim_documents(id) ON DELETE CASCADE,
    model VARCHAR(100) NOT NULL,
    summary TEXT NOT NULL,
    benefit_code VARCHAR(50) NOT NULL,
    evidence TEXT,
    confidence DECIMAL(5, 4) NOT NULL,
    benefit_percentage DECIMAL(5, 2) NOT NULL DEFAULT 0,
    policy_cover_amount DECIMAL(12, 2) NOT NULL,
    suggested_payout DECIMAL(12, 2) NOT NULL DEFAULT 0,
    needs_manual_review BOOLEAN NOT NULL DEFAULT TRUE,
    raw_response JSONB,
    analyzed_by UUID REFERENCES users(id) ON DELETE SET NULL,
    analyzed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
