CREATE TABLE tickets (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    draw_no INTEGER NOT NULL,
    numbers VARCHAR(17) NOT NULL,
    status VARCHAR(20) NOT NULL,
    source VARCHAR(20) NOT NULL,
    -- 결과 확인 전이면 NULL, 낙첨이면 0
    prize_rank INTEGER,
    purchased_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_tickets_user_draw ON tickets (user_id, draw_no);
CREATE INDEX idx_tickets_draw ON tickets (draw_no);
