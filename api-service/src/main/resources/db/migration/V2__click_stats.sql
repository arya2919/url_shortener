CREATE TABLE click_stats (id BIGSERIAL PRIMARY KEY, short_code VARCHAR(32) NOT NULL, day DATE NOT NULL, count BIGINT NOT NULL CHECK (count >= 0), CONSTRAINT uq_click_stats_code_day UNIQUE(short_code, day));
CREATE INDEX idx_click_stats_code_day ON click_stats(short_code, day);
