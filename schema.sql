-- MySQL Schema: bloodbank
-- 3 Tables Creation Script

CREATE DATABASE IF NOT EXISTS bloodbank;
USE bloodbank;

-- 1. Users Table
-- Id primary key number, Status varchar, Name varchar, Email email, contact numbers
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    status VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100),
    contact VARCHAR(20)
);

-- 2. Donor Management Table
-- Id primary key, name varchar, Bloodtype char(3), amount number, donations number
CREATE TABLE IF NOT EXISTS donor_management (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    bloodtype CHAR(3) NOT NULL,
    amount INT NOT NULL,
    donations INT NOT NULL DEFAULT 1
);

-- 3. Blood Requests Table (Recipient / Donor Response)
-- Id primary key, name varchar, bloodtype char(3), amount number, contact(number), Notes(varchar), donor_response(char(3))
CREATE TABLE IF NOT EXISTS blood_requests (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    bloodtype CHAR(3) NOT NULL,
    amount INT NOT NULL,
    contact VARCHAR(20),
    notes VARCHAR(255),
    donor_response CHAR(3)
);
