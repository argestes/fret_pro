CREATE TABLE app_user (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    display_name VARCHAR(80) NOT NULL,
    system_role VARCHAR(10) NOT NULL DEFAULT 'USER'
        CHECK (system_role IN ('USER', 'ADMIN')),
    password_hash VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_session (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    token_hash CHAR(64) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX user_session_user_id_idx ON user_session(user_id);
CREATE INDEX user_session_expires_at_idx ON user_session(expires_at);

CREATE TABLE song_project (
    id UUID PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    revision BIGINT NOT NULL CHECK (revision > 0),
    owner_id UUID NOT NULL REFERENCES app_user(id),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX song_project_updated_at_idx ON song_project(updated_at);

CREATE TABLE project_member (
    project_id UUID NOT NULL REFERENCES song_project(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    role VARCHAR(10) NOT NULL CHECK (role IN ('OWNER', 'EDITOR', 'VIEWER')),
    joined_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (project_id, user_id)
);
CREATE INDEX project_member_user_id_idx ON project_member(user_id);

CREATE TABLE song_section (
    id UUID NOT NULL,
    project_id UUID NOT NULL REFERENCES song_project(id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position >= 0),
    label VARCHAR(80) NOT NULL,
    root VARCHAR(32) NOT NULL,
    scale_type VARCHAR(64) NOT NULL,
    notes TEXT,
    PRIMARY KEY (project_id, id),
    UNIQUE (project_id, position)
);

CREATE TABLE project_invitation (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES song_project(id) ON DELETE CASCADE,
    email VARCHAR(254) NOT NULL,
    role VARCHAR(10) NOT NULL CHECK (role IN ('EDITOR', 'VIEWER')),
    token_hash CHAR(64) NOT NULL UNIQUE,
    invited_by UUID NOT NULL REFERENCES app_user(id),
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    accepted_at TIMESTAMPTZ,
    accepted_by UUID REFERENCES app_user(id)
);
CREATE UNIQUE INDEX project_invitation_pending_email_idx
    ON project_invitation(project_id, email)
    WHERE accepted_at IS NULL;
