# 🏦 Bank Management System

A robust, thread-safe banking system implemented in Java that supports multiple account types, transaction processing, persistence, and concurrent operations.

## 📋 Table of Contents
- [Features](#features)
- [Architecture](#architecture)
- [Account Types](#account-types)
- [Transaction Types](#transaction-types)
- [Getting Started](#getting-started)
- [Usage Guide](#usage-guide)
- [Testing](#testing)
- [System Components](#system-components)
- [Thread Safety](#thread-safety)
- [Logging & Monitoring](#logging--monitoring)
- [Technical Requirements](#technical-requirements)

## ✨ Features

### Core Functionality
- **Multi-account Support**: Checking and Savings accounts with distinct rules
- **Transaction Processing**: Async transaction handling with rollback capabilities
- **Account Management**: Create, view, and manage multiple accounts per customer
- **Authentication**: Secure password hashing using BCrypt
- **Persistence**: Automatic data serialization and deserialization
- **Concurrent Operations**: Thread-safe monetary operations with lock management

### Advanced Features
- **ATM Simulation**: Multi-threaded ATM operations for stress testing
- **Interest Calculation**: Automatic monthly interest for savings accounts
- **Transaction Fees**: 2% fee on checking account withdrawals/transfers
- **Daily Reports**: Automated system status reporting
- **Transaction History**: Complete audit trail for all accounts
- **Observer Pattern**: Real-time transaction logging and console output

### Key Design Patterns
- **Singleton**: Bank class ensures single system instance
- **Observer**: Transaction monitoring and logging
- **Strategy**: Account type-specific behaviors
- **Template Method**: Common account operations
- **Factory**: Account creation via AccountType enum

## 💳 Account Types

### Checking Account
- **Minimum Balance**: $5.00
- **Transaction Fee**: 2% on withdrawals and transfers
- **Best For**: Daily transactions and bill payments

### Saving Account
- **Minimum Balance**: $20.00
- **Monthly Transaction Limit**: 6 withdrawals/transfers
- **Interest Rate**: 23.5% APR (calculated monthly)
- **Best For**: Long-term savings and interest accumulation

## 🔄 Transaction Types

| Type     | Description                 | Fee                  | Requirements                           |
|----------|-----------------------------|----------------------|----------------------------------------|
| DEPOSIT  | Add money to account        | None                 | Valid destination account              |
| WITHDRAW | Remove money from account   | 2% (Checking)        | Sufficient balance + fee               |
| TRANSFER | Move money between accounts | 2% (Checking origin) | Different accounts, sufficient balance |
| INTEREST | Monthly interest deposit    | None                 | Savings account, 1 month elapsed       |
| FEE      | Transaction fee collection  | N/A                  | Automatic with qualifying transactions |

## 🚀 Getting Started

### Prerequisites
- Java 17 or higher
- Maven (for dependency management)
- BCrypt library for password hashing

### Dependencies
```xml
<dependency>
    <groupId>org.mindrot</groupId>
    <artifactId>jbcrypt</artifactId>
    <version>0.4</version>
</dependency>
<dependency>
    <groupId>org.junit.jupiter</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>5.9.2</version>
    <scope>test</scope>
</dependency>