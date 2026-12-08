CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(64) NOT NULL,
    recipient_user_id BIGINT NOT NULL,
    incident_id BIGINT NOT NULL,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(500) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    read_at TIMESTAMP(6) NULL,
    CONSTRAINT uk_notifications_event_recipient UNIQUE (event_id, recipient_user_id)
);

CREATE INDEX idx_notifications_recipient_created ON notifications (recipient_user_id, created_at);
CREATE INDEX idx_notifications_recipient_read ON notifications (recipient_user_id, is_read);
