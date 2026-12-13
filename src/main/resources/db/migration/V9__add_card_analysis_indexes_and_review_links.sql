ALTER TABLE public.card_analysis
    ADD CONSTRAINT card_analysis_source_review_from_fkey
        FOREIGN KEY (source_review_from_id) REFERENCES public.review(id),
    ADD CONSTRAINT card_analysis_source_review_through_fkey
        FOREIGN KEY (source_review_through_id) REFERENCES public.review(id);

CREATE INDEX review_card_id_review_id_exact_idx
    ON public.review (card_id, id DESC)
    WHERE snapshot_exact = true;

CREATE INDEX card_analysis_status_generated_at_idx
    ON public.card_analysis (status, generated_at);
