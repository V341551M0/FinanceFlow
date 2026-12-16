ALTER TABLE credit_cards
    ALTER COLUMN closing_day TYPE INTEGER,
    ALTER COLUMN due_day TYPE INTEGER;

ALTER TABLE credit_card_transactions
    ALTER COLUMN installment_number TYPE INTEGER,
    ALTER COLUMN installment_total TYPE INTEGER;
