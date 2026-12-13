CREATE TABLE public.card_analysis (
    id bigserial PRIMARY KEY,
    card_id int8 NOT NULL,
    source_review_from_id int8 NOT NULL,
    source_review_through_id int8 NOT NULL,
    source_review_count int4 NOT NULL,
    question_snapshot varchar(512) NOT NULL,
    expected_answer_snapshot text NOT NULL,
    reference_assessment varchar(32) NOT NULL,
    diagnosis text NOT NULL,
    proposed_answer text NULL,
    explanation text NOT NULL,
    analogy text NOT NULL,
    example text NOT NULL,
    memory_tip text NOT NULL,
    self_test_question text NOT NULL,
    self_test_answer text NOT NULL,
    confidence float8 NOT NULL,
    model varchar(128) NOT NULL,
    prompt_version varchar(100) NOT NULL,
    status varchar(16) NOT NULL DEFAULT 'PENDING',
    generated_at timestamptz(6) NOT NULL,
    decided_at timestamptz(6) NULL,
    accepted_answer text NULL,
    CONSTRAINT card_analysis_card_id_fkey
        FOREIGN KEY (card_id) REFERENCES public.card(id),
    CONSTRAINT card_analysis_reference_assessment_check
        CHECK (reference_assessment IN ('ADEQUATE', 'UPDATE_RECOMMENDED', 'VERIFY_SOURCE')),
    CONSTRAINT card_analysis_status_check
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    CONSTRAINT card_analysis_confidence_check
        CHECK (confidence >= 0 AND confidence <= 1),
    CONSTRAINT card_analysis_review_count_check
        CHECK (source_review_count > 0),
    CONSTRAINT card_analysis_review_window_unique
        UNIQUE (card_id, source_review_through_id)
);
