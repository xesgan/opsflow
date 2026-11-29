CREATE TABLE app_user (
                          id UUID PRIMARY KEY,
                          username VARCHAR(100) NOT NULL UNIQUE,
                          password_hash VARCHAR(255) NOT NULL,
                          role VARCHAR(30) NOT NULL,

                          CONSTRAINT chk_app_user_role
                              CHECK (role IN ('USER', 'SUPERVISOR', 'ADMIN'))
);