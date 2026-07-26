CREATE TABLE restaurant_submissions (
  id UUID PRIMARY KEY, name VARCHAR(255) NOT NULL, cuisine_type VARCHAR(255) NOT NULL,
  address VARCHAR(500) NOT NULL, postal_code VARCHAR(20) NOT NULL, locality VARCHAR(255) NOT NULL,
  fully_gluten_free BOOLEAN NOT NULL, document_key VARCHAR(500), status VARCHAR(30) NOT NULL,
  review_comment TEXT, reviewed_by VARCHAR(255), created_at TIMESTAMP WITH TIME ZONE NOT NULL, reviewed_at TIMESTAMP WITH TIME ZONE
);
