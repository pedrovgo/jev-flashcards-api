CREATE TABLE public.review (
	id SERIAL PRIMARY KEY,
	reviewed_at timestamptz(6) NOT NULL,
	answer varchar(4096) NOT NULL,
	score float8 NOT NULL,
	state varchar(255) NOT NULL,
	stability float8 NOT NULL,
	difficulty float8 NOT NULL,
	card_id int8 NOT NULL,
	CONSTRAINT review_state_check CHECK (((state)::text = ANY ((ARRAY['LEARNING'::character varying, 'REVIEW'::character varying, 'RELEARNING'::character varying])::text[]))),
	CONSTRAINT review_card_id_fkey FOREIGN KEY (card_id) REFERENCES public.card(id)
);