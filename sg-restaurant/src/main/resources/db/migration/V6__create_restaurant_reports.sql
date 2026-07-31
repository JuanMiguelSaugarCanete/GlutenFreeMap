CREATE TABLE restaurant_reports (
  id UUID PRIMARY KEY,
  submission_id UUID NOT NULL,
  reporter_identifier VARCHAR(255) NOT NULL,
  reason VARCHAR(50) NOT NULL,
  comment TEXT,
  status VARCHAR(30) NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL,
  resolved_by VARCHAR(255),
  resolution_comment TEXT,
  resolved_at TIMESTAMP WITH TIME ZONE
);
CREATE INDEX idx_restaurant_reports_submission_id ON restaurant_reports(submission_id);
