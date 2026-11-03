# ClientFlow CRM

A full-stack Customer Relationship Management (CRM) application built using Java, Spring Boot, Thymeleaf, Spring Security, Hibernate, and MySQL.

Manage customers, leads, sales pipelines, follow-ups, and business activities through a centralized dashboard.

Live Demo: https://clientflow-crm-1071.onrender.com/login

GitHub Repository: https://github.com/sunny-kumar12/clientflow-crm

## Live Demo

- Application: https://clientflow-crm-1071.onrender.com/login
- Hosting: Render
- Database: TiDB Cloud

Note: The application uses Render's free hosting plan. The service may sleep after inactivity, so the first request can take some time to load.

## Demo Login Credentials

Recruiters and visitors can use the following demo accounts to explore the application and test role-based functionality.

| Role | Username | Password |
|---|---|---|
| Admin | admin | admin |
| Sales | sales | sales |

### Admin Account
- Access the CRM dashboard.
- Manage customer records.
- Create and manage leads.
- Access administrative operations.
- Archive customers and leads where permitted.
- Explore Admin-specific permissions.

### Sales Account
- Access the CRM dashboard.
- View and manage customer information.
- Create and manage leads.
- Update lead stages.
- Explore the sales pipeline.
- Test Sales-specific permissions.

**Login URL:** https://clientflow-crm-1071.onrender.com/login

Note: These are public demo credentials intended only for project evaluation. Please do not use demo accounts for real or sensitive business data.

## Features

### Dashboard
- Overview of customers and leads.
- Real-time statistics from the database.
- Recent customer activity.
- Centralized navigation.

### Customer Management
- Add, view, and edit customers.
- Search and paginate customer records.
- Manage customer information and status.
- Archive customers with Admin permissions.

### Lead Management
- Create and manage sales leads.
- Update lead information and stages.
- Track estimated lead values.
- Organize leads through a sales pipeline.

### Sales Pipeline
- New
- Contacted
- Qualified
- Proposal
- Won
- Lost

### Authentication and Authorization
- Secure login using Spring Security.
- Role-based access control.
- Separate Admin and Sales user roles.
- Password encryption using BCrypt.
- Restricted administrative operations.

### Additional Modules
- Customer interactions.
- Follow-up tasks.
- Reports.
- Application settings.

## Technology Stack

| Category | Technologies |
|---|---|
| Backend | Java 17, Spring Boot |
| Frontend | Thymeleaf, HTML, CSS, JavaScript |
| Security | Spring Security, BCrypt |
| ORM | Hibernate, Spring Data JPA |
| Database | MySQL 8, TiDB Cloud |
| Build Tool | Maven |
| Containerization | Docker, Docker Compose |
| Deployment | Render |
| Version Control | Git, GitHub |

## Application Architecture

The application follows a layered Spring MVC architecture.

    Browser
       |
       v
    Thymeleaf Frontend
       |
       v
    Spring MVC Controllers
       |
       v
    Service Layer
       |
       v
    Repository Layer
       |
       v
    Hibernate / Spring Data JPA
       |
       v
    MySQL / TiDB Cloud

## Main Modules

| Module | Description |
|---|---|
| Dashboard | Displays CRM statistics and recent records |
| Customers | Customer creation, editing, searching, and management |
| Leads | Lead creation and management |
| Sales Pipeline | Tracks leads through different sales stages |
| Interactions | Records customer interactions |
| Follow-up Tasks | Manages upcoming follow-ups |
| Reports | Provides business insights |
| Settings | Application configuration |

## User Roles

### Admin
- Access the dashboard.
- Manage customers and leads.
- Archive customers and leads.
- Access administrative operations.

### Sales
- Access the dashboard.
- Manage customer and lead information.
- Update lead stages.
- Work with sales pipeline records.
- Perform permitted sales operations.

## Database

The application uses a relational database.

Main tables include:
- customers
- leads
- app_users

Hibernate handles entity persistence through Spring Data JPA.

## Cloud Deployment Architecture

    GitHub Repository
           |
           v
    Render Cloud Hosting
           |
           v
    Spring Boot Application
           |
           v
    TiDB Cloud Database

The application is deployed using Docker on Render and connects to a cloud-hosted TiDB database.

## Run Locally

### Prerequisites

Install the following:
- Java 17 or later
- Maven
- Docker Desktop
- Git

### 1. Clone the Repository

    git clone https://github.com/sunny-kumar12/clientflow-crm.git

### 2. Navigate to the Project Directory

    cd clientflow-crm

### 3. Configure Environment Variables

Copy the example environment file.

Windows PowerShell:

    Copy-Item .env.example .env

Update the .env file with your local database and application configuration.

### 4. Start the Application Using Docker

    docker compose up -d --build

### 5. Access the Application

Open your browser:

    http://localhost:8080/login

The local MySQL database is available on port 3307 when using the provided Docker Compose configuration.

## Run Without Docker

You can also run the application using Maven.

### 1. Build the Project

    mvn clean install

### 2. Start the Application

    mvn spring-boot:run

Make sure your MySQL database is running and the database connection settings are configured correctly.

## Security Notes

- Do not commit .env files or production credentials to GitHub.
- Configure database credentials using environment variables.
- Use strong passwords for Admin and Sales accounts.
- Production database access should use encrypted connections.
- Public demo credentials must only be used for evaluation.

## Future Improvements

- REST API integration.
- Advanced reporting and analytics.
- Email notifications and reminders.
- Customer activity timeline.
- Dashboard charts and visualizations.
- Automated testing.
- Improved mobile responsiveness.

## Author

Sunny Kumar

B.Tech – Computer Science and Engineering

GitHub: https://github.com/sunny-kumar12

---

If you find this project useful, consider giving it a star on GitHub!
