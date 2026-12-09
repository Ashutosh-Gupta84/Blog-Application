# Blog Application

[![CI](https://github.com/Ashutosh-Gupta84/Blog-Application/actions/workflows/ci.yml/badge.svg)](https://github.com/Ashutosh-Gupta84/Blog-Application/actions/workflows/ci.yml)

A blog management web app built with **Spring Boot, Spring Security, Thymeleaf and MySQL**.
Users sign up, log in, and manage their own blogs. Each user also gets a report of the
top 5 words they use most often.

## Features

- **Sign up and log in.** Passwords are hashed with BCrypt. Login and logout use Spring Security sessions.
- **Personal dashboard** that lists only your own blogs, newest first.
- **Create, edit and delete** blogs. You can only change blogs you wrote.
- **Word-frequency report** of your top 5 words, shown as a bar chart (common words like "the" are filtered out).
- **Role-based access**: `USER` and `ADMIN` roles. Admins get an admin panel listing every blog and user, and can remove any blog for moderation.
- **Clean, responsive UI** with a shared stylesheet and Thymeleaf layout fragments.
- **CSRF protection** on every form.
- **Integration tests** (MockMvc with an in-memory H2 database) for login, password hashing, ownership rules, CSRF and admin access.

## Screenshots

| Login | Dashboard |
|---|---|
| ![Login](docs/screenshots/login.png) | ![Dashboard](docs/screenshots/dashboard.png) |

| Write a blog | Word report |
|---|---|
| ![New blog](docs/screenshots/create.png) | ![Word report](docs/screenshots/report.png) |

| Admin panel | Sign up |
|---|---|
| ![Admin panel](docs/screenshots/admin.png) | ![Sign up](docs/screenshots/signup.png) |

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3, Spring Security, Spring Data JPA |
| Views | Thymeleaf |
| Database | MySQL |
| Build | Maven (wrapper included) |

## Running locally

**Prerequisites:** Java 17 or newer, and MySQL running on `localhost:3306`.

1. Clone the repository:
   ```bash
   git clone https://github.com/Ashutosh-Gupta84/Blog-Application.git
   cd Blog-Application
   ```
2. Create the database. The tables are created automatically on first run:
   ```sql
   CREATE DATABASE blogd;
   ```
3. Provide your database credentials as environment variables. They are not stored in the code:
   ```bash
   export DB_USERNAME=root          # optional, defaults to root
   export DB_PASSWORD=your-password
   export ADMIN_USERNAMES=yourname  # optional: these usernames get the ADMIN role
   ```
4. Start the app:
   ```bash
   ./mvnw spring-boot:run
   ```
5. Open http://localhost:8081/auth/signup, create an account, then log in.

## Pages

| URL | Method | Description |
|---|---|---|
| `/auth/signup` | GET / POST | Sign-up form |
| `/auth/login` | GET / POST | Login form (POST is handled by Spring Security) |
| `/logout` | POST | Log out |
| `/blogs/dashboard` | GET | Your blogs |
| `/blogs/create` | GET / POST | Write a new blog |
| `/blogs/{id}/edit` | GET | Edit form (owner only) |
| `/blogs/{id}/update` | POST | Save changes (owner only) |
| `/blogs/{id}/delete` | POST | Delete a blog (owner only) |
| `/report` | GET | Your top 5 words |
| `/admin` | GET | Admin panel: all blogs and users (ADMIN only) |
| `/admin/blogs/{id}/delete` | POST | Remove any blog (ADMIN only) |

Every page except sign-up and login requires you to be logged in.

## Tests

```bash
./mvnw verify   # uses an in-memory H2 database, so no MySQL is needed
```

## Project structure

```
src/main/java/com/ashutosh/BlogApp
├── config/        SecurityConfig (login, BCrypt, roles), AdminBootstrap
├── controllers/   Auth, Blog, Report and Admin controllers
├── dto/           BlogRequest form object
├── entity/        User, Blog (JPA entities)
├── repository/    Spring Data repositories
└── service/       Business logic (auth, blogs, report)
```

> **Upgrading from an older version?** Earlier versions stored passwords in plain text.
> Those accounts can't log in any more. Sign up again, or clear the `users` table.

## License

[MIT](LICENSE)
