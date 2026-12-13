ALTER TABLE public.review
    ADD COLUMN question_snapshot varchar(512),
    ADD COLUMN expected_answer_snapshot varchar(4096),
    ADD COLUMN rating varchar(16),
    ADD COLUMN snapshot_exact boolean NOT NULL DEFAULT false;

UPDATE public.review r
SET question_snapshot = c.question,
    expected_answer_snapshot = c.answer,
    rating = CASE
        WHEN r.score >= 90 THEN 'EASY'
        WHEN r.score >= 80 THEN 'GOOD'
        WHEN r.score >= 70 THEN 'HARD'
        ELSE 'AGAIN'
    END
FROM public.card c
WHERE c.id = r.card_id;

ALTER TABLE public.review
    ALTER COLUMN question_snapshot SET NOT NULL,
    ALTER COLUMN expected_answer_snapshot SET NOT NULL,
    ALTER COLUMN rating SET NOT NULL;
