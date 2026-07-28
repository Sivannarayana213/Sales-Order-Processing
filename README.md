# Sales Order Processing System

A full-stack Sales Order Processing application built using **Spring Boot** and **React** that helps businesses manage customers, products, inventory, sales orders, invoices, and payments efficiently.

---

## Overview

The Sales Order Processing System automates the complete sales workflow from customer order placement to inventory updates and invoice generation.

This project demonstrates enterprise backend development using Spring Boot with secure REST APIs, JWT authentication, database management, and a modern React frontend.

---

## Features

### Authentication & Authorization

- JWT Authentication
- Role-Based Access Control (Admin, Manager, Sales Executive)
- Secure Login
- Password Encryption using BCrypt

### Customer Management

- Create Customer
- Update Customer
- Delete Customer
- Customer Search

### Product Management

- Add Products
- Update Products
- Delete Products
- Product Categories

### Inventory Management

- Stock Tracking
- Low Stock Alerts
- Automatic Stock Deduction
- Inventory Status

### Sales Order Management

- Create Sales Orders
- Update Orders
- Cancel Orders
- Order History
- Order Status

### Invoice Management

- Generate Invoice
- Payment Status
- Sales Summary

### Dashboard

- Total Customers
- Total Orders
- Total Revenue
- Available Inventory

---

## Technology Stack

### Backend

- Java 21
- Spring Boot
- Spring Security
- Spring Data JPA
- Hibernate
- PostgreSQL
- JWT Authentication
- Maven
- Swagger/OpenAPI

### Frontend

- React
- Vite
- Axios
- Bootstrap / Tailwind CSS

### Tools

- Git
- GitHub
- Postman
- IntelliJ IDEA
- VS Code

---

## Project Architecture

```
Frontend (React)

        │

REST API

        │

Spring Boot

Controller
Service
Repository
Security

        │

PostgreSQL Database
```

---

## Database Design

Main Tables

- Users
- Roles
- Customers
- Products
- Categories
- Inventory
- SalesOrders
- OrderItems
- Payments
- Invoices

---

## REST APIs

### Authentication

- POST /api/auth/register
- POST /api/auth/login

### Customer

- GET /api/customers
- POST /api/customers
- PUT /api/customers/{id}
- DELETE /api/customers/{id}

### Product

- GET /api/products
- POST /api/products
- PUT /api/products/{id}
- DELETE /api/products/{id}

### Orders

- GET /api/orders
- POST /api/orders
- PUT /api/orders/{id}
- DELETE /api/orders/{id}

---

## Security

- JWT Authentication
- BCrypt Password Encryption
- Role-Based Authorization
- Protected REST APIs
- Spring Security

---

## Installation

### Clone Repository

```bash
git clone https://github.com/Sivannarayana213/Sales-Order-Processing.git
```

### Backend

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

### Frontend

```bash
cd frontend
npm install
npm run dev
```

---

## Screenshots

> Add screenshots here

- Login
- Dashboard
- Customer Module
- Product Module
- Order Module
- Invoice Module

---

## Future Improvements

- Docker Support
- Email Notifications
- PDF Invoice Generation
- Redis Caching
- Kafka Integration
- AWS Deployment
- Unit Testing
- CI/CD Pipeline

---

## Learning Outcomes

Through this project, I gained hands-on experience with:

- Spring Boot
- Spring Security
- JWT Authentication
- REST API Development
- PostgreSQL
- React Integration
- Database Design
- Backend Architecture
- API Documentation
- Git & GitHub

---

## Author

**Bojja Venkata Sivannarayana**

GitHub:
https://github.com/Sivannarayana213

LinkedIn:
(Add your LinkedIn profile)
