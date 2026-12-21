ALTER TABLE user_music
  ADD COLUMN original_pdf_path VARCHAR(512) NULL,
  ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0;

CREATE INDEX idx_user_music_deleted_status ON user_music (deleted, status);
CREATE INDEX idx_user_music_user_deleted ON user_music (user_id, deleted);
