ALTER TABLE public.card_analysis
    ADD COLUMN summary text;

UPDATE public.card_analysis
SET summary = explanation;

ALTER TABLE public.card_analysis
    ALTER COLUMN summary SET NOT NULL,
    DROP COLUMN explanation,
    DROP COLUMN analogy,
    DROP COLUMN example,
    DROP COLUMN memory_tip,
    DROP COLUMN self_test_question,
    DROP COLUMN self_test_answer;
