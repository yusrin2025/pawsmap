-- PawsMap database schema (MySQL / MariaDB)
-- Create the database in your hosting control panel first (or uncomment the next two lines locally),
-- then import this file with phpMyAdmin > Import.

-- CREATE DATABASE IF NOT EXISTS pawsmap CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- USE pawsmap;

CREATE TABLE IF NOT EXISTS reports (
    id            INT UNSIGNED NOT NULL AUTO_INCREMENT,
    username      VARCHAR(30)  NOT NULL,                       -- reporter name
    category      ENUM('Needs Help','Feeding Spot','Up for Adoption') NOT NULL,
    description   VARCHAR(500) NOT NULL,                       -- animal type, colour, condition, number, contact
    latitude      DECIMAL(9,6) NOT NULL,                       -- GPS latitude  (-90 .. 90)
    longitude     DECIMAL(9,6) NOT NULL,                       -- GPS longitude (-180 .. 180)
    location_name VARCHAR(150) NOT NULL DEFAULT '',            -- readable place name from the phone (best effort)
    device_info   VARCHAR(200) NOT NULL DEFAULT '',            -- device model / Android version sent by the app
    user_agent    VARCHAR(255) NOT NULL DEFAULT '',            -- HTTP User-Agent seen by the server
    created_at    DATETIME     NOT NULL,                       -- date and time of the report (server time, Asia/Kuala_Lumpur)
    PRIMARY KEY (id),
    KEY idx_created_at (created_at),
    KEY idx_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
