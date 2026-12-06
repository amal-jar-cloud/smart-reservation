-- Idempotent: safe to run every time the server starts.
-- btree_gist is created by infra/postgres/init.sql.

CREATE TABLE IF NOT EXISTS users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(150) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER',
    category      VARCHAR(20)  NOT NULL DEFAULT 'STUDENT',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

ALTER TABLE users ADD COLUMN IF NOT EXISTS category VARCHAR(20) NOT NULL DEFAULT 'STUDENT';

CREATE TABLE IF NOT EXISTS resources (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    type        VARCHAR(30)  NOT NULL,
    description TEXT,
    location    VARCHAR(150),
    capacity    INT          NOT NULL CHECK (capacity > 0),
    status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS reservations (
    id          BIGSERIAL PRIMARY KEY,
    resource_id BIGINT       NOT NULL REFERENCES resources (id),
    user_id     BIGINT       NOT NULL REFERENCES users (id),
    start_time  TIMESTAMPTZ  NOT NULL,
    end_time    TIMESTAMPTZ  NOT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'CONFIRMED',
    purpose     TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (end_time > start_time)
);

-- When a reservation was last booked or cancelled. Feeds the activity feed.
ALTER TABLE reservations ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now();

-- Seats taken by one booking. A shared resource can hold several bookings at once, up to its capacity.
ALTER TABLE reservations ADD COLUMN IF NOT EXISTS seats INT NOT NULL DEFAULT 1;
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'seats_positive') THEN
        ALTER TABLE reservations ADD CONSTRAINT seats_positive CHECK (seats > 0);
    END IF;
END $$;

-- Replaced by the seat count in code: the exclusion constraint would forbid any shared booking.
ALTER TABLE reservations DROP CONSTRAINT IF EXISTS no_double_booking;