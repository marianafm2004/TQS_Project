-- =========================================
-- NEW SCHEMA FOR SCOUT & SCOUTS
-- =========================================

-- USERS
CREATE TABLE app_user (
    id BIGSERIAL PRIMARY KEY,
    full_name         VARCHAR(120) NOT NULL,
    email             VARCHAR(255) NOT NULL UNIQUE,
    password_hash     VARCHAR(255) NOT NULL,
    role              VARCHAR(20)  NOT NULL DEFAULT 'RENTER',
    phone             VARCHAR(40),
    location          VARCHAR(255),
    bio               TEXT,
    member_since      DATE         NOT NULL DEFAULT CURRENT_DATE,
    verified_owner    BOOLEAN      NOT NULL DEFAULT FALSE,
    notifications_enabled BOOLEAN  NOT NULL DEFAULT TRUE,
    private_profile   BOOLEAN      NOT NULL DEFAULT FALSE,
active            BOOLEAN      NOT NULL DEFAULT TRUE,
    avg_rating        NUMERIC(3,2) NOT NULL DEFAULT 0.0,
    rating_count      INTEGER      NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_app_user_email ON app_user(email);

--
 ADMIN CODES (for admin registration)
CREATE TABLE admin_code (
    id BIGSERIAL PRIMARY KEY,
    code_hash   VARCHAR(255) NOT NULL,
    description TEXT,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- CATEGORIES
CREATE TABLE category (
    id BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    slug        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ITEMS
CREATE TABLE item (
    id BIGSERIAL PRIMARY KEY,
    owner_id     BIGINT      NOT NULL REFERENCES app_user(id),
    category_id  BIGINT               REFERENCES category(id),
    name         VARCHAR(150) NOT NULL,
    description  TEXT,
    location     VARCHAR(255),
    condition    VARCHAR(80),
    price_per_day NUMERIC(10,2) NOT NULL,
    status       VARCHAR(20)    NOT NULL DEFAULT 'AVAILABLE',
    image_url    VARCHAR(255),
    avg_rating   NUMERIC(3,2)   NOT NULL DEFAULT 0.0,
    rating_count INTEGER        NOT NULL DEFAULT 0,
    total_rentals INTEGER       NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_item_status   ON item(status);
CREATE INDEX idx_item_owner    ON item(owner_id);
CREATE INDEX idx_item_category ON item(category_id);

-- RENTALS
CREATE TABLE rental (
    id BIGSERIAL PRIMARY KEY,
    item_id     BIGINT      NOT NULL REFERENCES item(id),
    renter_id   BIGINT      NOT NULL REFERENCES app_user(id),
    owner_id    BIGINT      NOT NULL REFERENCES app_user(id),
    start_date  DATE        NOT NULL,
    end_date    DATE        NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    daily_price NUMERIC(10,2) NOT NULL,
    total_price NUMERIC(10,2) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_rental_item   ON rental(item_id);
CREATE INDEX idx_rental_renter ON rental(renter_id);
CREATE INDEX idx_rental_owner  ON rental(owner_id);

-- REVIEWS
CREATE TABLE review (
    id BIGSERIAL PRIMARY KEY,
    item_id    BIGINT      NOT NULL REFERENCES item(id),
    owner_id   BIGINT      NOT NULL REFERENCES app_user(id),
    renter_id  BIGINT      NOT NULL REFERENCES app_user(id),
    rental_id  BIGINT               REFERENCES rental(id),
    rating     SMALLINT    NOT NULL,
    comment    TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_review_rating CHECK (rating BETWEEN 1 AND 5)
);

CREATE INDEX idx_review_item   ON review(item_id);
CREATE INDEX idx_review_owner  ON review(owner_id);
CREATE INDEX idx_review_renter ON review(renter_id);

-- WISHLIST
CREATE TABLE wishlist_item (
    id BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES app_user(id),
    item_id    BIGINT      NOT NULL REFERENCES item(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_wishlist_user_item UNIQUE(user_id, item_id)
);

CREATE INDEX idx_wishlist_user ON wishlist_item(user_id);
CREATE INDEX idx_wishlist_item ON wishlist_item(item_id);

-- CONVERSATIONS (messaging between renter & owner, possibly about an item)
CREATE TABLE conversation (
    id BIGSERIAL PRIMARY KEY,
    item_id         BIGINT               REFERENCES item(id),
    renter_id       BIGINT      NOT NULL REFERENCES app_user(id),
    owner_id        BIGINT      NOT NULL REFERENCES app_user(id),
    status          VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    last_message_at TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_conversation_item  ON conversation(item_id);
CREATE INDEX idx_conversation_renter ON conversation(renter_id);
CREATE INDEX idx_conversation_owner  ON conversation(owner_id);

-- MESSAGES
CREATE TABLE message (
    id BIGSERIAL PRIMARY KEY,
    conversation_id BIGINT      NOT NULL REFERENCES conversation(id) ON DELETE CASCADE,
    sender_id       BIGINT      NOT NULL REFERENCES app_user(id),
    sender_type     VARCHAR(20) NOT NULL,
    content         TEXT        NOT NULL,
    read            BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_message_conversation ON message(conversation_id);
CREATE INDEX idx_message_sender       ON message(sender_id);

-- NOVO: TABELA DE NOTIFICAÇÕES
CREATE TABLE notification (
    id BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES app_user(id),
    type        VARCHAR(50) NOT NULL, -- e.g., 'NEW_MESSAGE', 'RENTAL_PICKUP_DUE', 'RENTAL_STATUS_UPDATE'
    content     TEXT        NOT NULL, -- Mensagem a ser exibida (Ex: "O seu aluguer está pronto para levantamento")
    related_id  BIGINT,     -- ID relacionado (Ex: rental_id, message_id)
    is_read     BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notification_user_read ON notification(user_id, is_read);