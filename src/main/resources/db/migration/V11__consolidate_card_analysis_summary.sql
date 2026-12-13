UPDATE public.card_analysis
SET summary = CASE
    WHEN diagnosis IS NULL OR diagnosis = '' THEN summary
    ELSE diagnosis || '. ' || summary
END;

ALTER TABLE public.card_analysis
    DROP COLUMN diagnosis;
