-- ============================================
-- SplitApp – Shared Expense Manager
-- Database Script for XAMPP / phpMyAdmin
-- ============================================

CREATE DATABASE IF NOT EXISTS splitapp_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE splitapp_db;

-- -----------------------------------------------
-- Table: users
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name  VARCHAR(100) NOT NULL,
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -----------------------------------------------
-- Table: groups
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS `groups` (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(150) NOT NULL,
    description  VARCHAR(500),
    creator_id   INT NOT NULL,
    invite_code  VARCHAR(10) NOT NULL UNIQUE,
    created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_group_creator FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -----------------------------------------------
-- Table: group_members
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS group_members (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    group_id  INT NOT NULL,
    user_id   INT NOT NULL,
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_group_member (group_id, user_id),
    CONSTRAINT fk_gm_group FOREIGN KEY (group_id) REFERENCES `groups`(id) ON DELETE CASCADE,
    CONSTRAINT fk_gm_user  FOREIGN KEY (user_id)  REFERENCES users(id)    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -----------------------------------------------
-- Table: expenses
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS expenses (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    group_id        INT NOT NULL,
    paid_by_user_id INT NOT NULL,
    amount          DECIMAL(10,2) NOT NULL,
    description     VARCHAR(300) NOT NULL,
    category        ENUM('Food','Transport','Accommodation','Entertainment','Utilities','Shopping','Other') DEFAULT 'Other',
    expense_date    DATE NOT NULL,
    split_type      ENUM('equal','percentage') DEFAULT 'equal',
    created_by      INT NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_exp_group  FOREIGN KEY (group_id)        REFERENCES `groups`(id) ON DELETE CASCADE,
    CONSTRAINT fk_exp_payer  FOREIGN KEY (paid_by_user_id) REFERENCES users(id),
    CONSTRAINT fk_exp_creator FOREIGN KEY (created_by)     REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -----------------------------------------------
-- Table: expense_participants
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS expense_participants (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    expense_id   INT NOT NULL,
    user_id      INT NOT NULL,
    share_amount DECIMAL(10,2) NOT NULL,
    UNIQUE KEY uq_participant (expense_id, user_id),
    CONSTRAINT fk_ep_expense FOREIGN KEY (expense_id) REFERENCES expenses(id) ON DELETE CASCADE,
    CONSTRAINT fk_ep_user    FOREIGN KEY (user_id)    REFERENCES users(id)    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -----------------------------------------------
-- Indexes
-- -----------------------------------------------
CREATE INDEX idx_expenses_group    ON expenses            (group_id);
CREATE INDEX idx_expenses_date     ON expenses            (expense_date);
CREATE INDEX idx_participants_exp  ON expense_participants(expense_id);
CREATE INDEX idx_gm_user           ON group_members       (user_id);

-- -----------------------------------------------
-- Test user (password: Test1234!)
-- -----------------------------------------------
INSERT INTO users (email, password_hash, display_name) VALUES
('test@splitapp.md', '$2a$12$7QBwORB8qC7z6WA7mCDEOOfcAaP0DPLm2mHF9R5dV6JRkUqm1Lg8.', 'Test User');
