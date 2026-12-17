CREATE TABLE companies (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    domain VARCHAR(255) NOT NULL UNIQUE,
    website VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE resources (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE actions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    company_id INT NULL,
    name VARCHAR(100) NOT NULL,
    is_global_admin BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE (company_id, name),
    FOREIGN KEY (company_id) REFERENCES companies (id) ON DELETE CASCADE
);

CREATE TABLE role_permissions (
    role_id INT NOT NULL,
    resource_id INT NOT NULL,
    action_id INT NOT NULL,

    PRIMARY KEY (role_id, resource_id, action_id),
    FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE,
    FOREIGN KEY (resource_id) REFERENCES resources (id) ON DELETE CASCADE,
    FOREIGN KEY (action_id) REFERENCES actions (id) ON DELETE CASCADE
);

CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    company_id INT NULL,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    password_hash TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (company_id) REFERENCES companies (id),
    CHECK (
        (role = 'USER' AND company_id IS NOT NULL)
        OR (role = 'ADMIN' AND company_id IS NULL)
    )
);

CREATE TABLE user_roles (
    user_id INT NOT NULL,
    role_id INT NOT NULL,

    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
);

CREATE TABLE user_permissions (
    user_id INT NOT NULL,
    resource_id INT NOT NULL,
    action_id INT NOT NULL,
    allowed BOOLEAN NOT NULL DEFAULT TRUE,

    PRIMARY KEY (user_id, resource_id, action_id),
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    FOREIGN KEY (resource_id) REFERENCES resources (id) ON DELETE CASCADE,
    FOREIGN KEY (action_id) REFERENCES actions (id) ON DELETE CASCADE
);

CREATE TABLE icps (
    id INT AUTO_INCREMENT PRIMARY KEY,
    company_id INT NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    industries JSON,
    hq_countries JSON,
    min_size INT CHECK (min_size >= 0),
    max_size INT CHECK (max_size >= 0),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE (company_id, id),
    FOREIGN KEY (company_id) REFERENCES companies (id),
    CHECK (min_size <= max_size)
);

CREATE TABLE accounts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    company_id INT NOT NULL,
    apollo_org_id VARCHAR(100),
    domain VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    website VARCHAR(500),
    industry VARCHAR(255),
    hq_country VARCHAR(100),
    employee_count INT CHECK (employee_count >= 0),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE (company_id, id),
    UNIQUE (company_id, domain),
    UNIQUE (company_id, apollo_org_id),
    FOREIGN KEY (company_id) REFERENCES companies (id)
);

CREATE TABLE icp_accounts (
    company_id INT NOT NULL,
    icp_id INT NOT NULL,
    account_id INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (company_id, icp_id, account_id),
    FOREIGN KEY (company_id, icp_id)
        REFERENCES icps (company_id, id) ON DELETE CASCADE,
    FOREIGN KEY (company_id, account_id)
        REFERENCES accounts (company_id, id)
);

INSERT INTO resources (name) VALUES ('ICP'), ('PROSPECT');
INSERT INTO actions (name) VALUES ('CREATE'), ('READ'), ('UPDATE'), ('DELETE');

INSERT INTO roles (id, company_id, name, is_global_admin) VALUES
(1, NULL, 'ADMIN', TRUE),
(2, NULL, 'USER', FALSE);

INSERT INTO role_permissions (role_id, resource_id, action_id)
SELECT 2, r.id, a.id
FROM resources r
JOIN actions a
WHERE (r.name = 'ICP' AND a.name IN ('CREATE', 'READ', 'UPDATE'))
   OR (r.name = 'PROSPECT' AND a.name = 'READ');
