# 💸 SplitApp – Shared Expense Manager

A JavaFX desktop application for managing shared expenses in groups.

## Setup

### 1. Database
- Start XAMPP → start Apache + MySQL
- Open phpMyAdmin → Import → choose `database/splitapp.sql` → Go

### 2. Config
`src/main/resources/com/splitapp/config.properties` — only edit if your MySQL password is not blank.

### 3. Run
```
mvn javafx:run
```
or double-click `run.bat`

---

## Features

| Feature | Description |
|---------|-------------|
| 👥 Groups | Create/edit/delete groups, invite others with a code |
| 💰 Expenses | Add expenses with equal or % split, filter by category/search |
| ⚖ Balances | Real-time net balance per member (green = owed, red = owes) |
| 🔄 Debt Simplification | Greedy algorithm minimises number of payments |
| 📊 Charts | Pie chart by category, bar chart per member |
| 📄 PDF Export | Full report: expenses, balances, simplified payments |
| 🔐 Auth | Register/login with BCrypt hashed passwords |

## Test Account
- Email: `test@splitapp.md`
- Password: `Test1234!`
