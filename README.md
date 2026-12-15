# Blog Application

[![CI](https://github.com/Ashutosh-Gupta84/Blog-Application/actions/workflows/ci.yml/badge.svg)](https://github.com/Ashutosh-Gupta84/Blog-Application/actions/workflows/ci.yml)
[![Coverage](https://img.shields.io/badge/coverage-%E2%89%A580%25%20lines-brightgreen)](https://github.com/Ashutosh-Gupta84/Blog-Application/actions/workflows/ci.yml)

**Live demo:** https://blog-app-wgdo.onrender.com  
Log in as `demo` / `demo12345` (writer) or `admin` / `admin12345` (admin).  
_Free hosting: the first visit after a quiet spell can take about a minute while the app wakes up. Demo data resets on restart._

A blogging platform built with **Spring Boot 4, Java 25, Spring Security, Thymeleaf and MySQL**.
Users write posts in **Markdown** (rendered safely, raw HTML is escaped), **like** and comment on posts,
explore and search everyone's posts, and get a report of the words they use most. A read-only
**JSON API** serves the same posts. Admins moderate posts and comments. It ships with Docker, 42 tests,
an 80% coverage gate in CI, and a live demo.

## Features

- **Sign up and log in.** Passwords are hashed with BCrypt. Login and logout use Spring Security sessions.
- **Personal dashboard** that lists only your own blogs, newest first.
- **Create, edit and delete** blogs. You can only change blogs you wrote.
- **Markdown posts**: headings, lists, links, bold and code blocks, rendered safely (raw HTML is escaped, links get `rel="nofollow"`).
- **Likes**: one like per reader per post, toggled with a button; like counts show on the Explore cards.
- **Read-only JSON API** at `/api/posts` (search, paging, likes and comment counts) and `/api/posts/{id}` (Markdown and rendered HTML), secured with HTTP Basic.
- **Explore feed** of everyone's blogs, **searchable** by title, text or author and **paginated** (9 per page).
- **Comments** on every post. The comment's author, the post's author and admins can delete a comment.
- **Publish dates** on posts and comments.
- **Word-frequency report** of your top 5 words, shown as a bar chart (common words like "the" are filtered out).
- **Role-based access**: `USER` and `ADMIN` roles. Admins get an admin panel listing every blog and user, and can remove any blog for moderation.
- **Clean, responsive UI** with a shared stylesheet and Thymeleaf layout fragments.
- **Form validation** with Bean Validation (`@Valid`, `@NotBlank`, `@Size`): an invalid post, edit or comment
  comes back with your text kept and a message next to the field, never an error page.
- **CSRF protection** on every form. A form left open while the server restarted returns you to the login
  page with a "session expired" message.
- **Activity log** of created, edited and deleted posts and new comments.
- **42 tests** (MockMvc with an in-memory H2 database) for login, password hashing, ownership rules,
  CSRF, admin access, search, paging, comment permissions, form validation, Markdown rendering, likes and the JSON API.
- **Demo mode** with sample users, posts and comments (no MySQL needed), **Docker** image and Docker Compose setup,
  and a health endpoint at `/actuator/health`.
- **Fast startup:** the image ships a Java 25 AOT cache, so the app starts in about 2.4 s instead of 6 s (measured in CI
  on every build).

## Screenshots

| Explore | Post with comments |
|---|---|
| ![Explore](docs/screenshots/explore.png) | ![Post with comments](docs/screenshots/post.png) |

| Search | Dashboard |
|---|---|
| ![Search](docs/screenshots/search.png) | ![Dashboard](docs/screenshots/dashboard.png) |

| Write a blog | Word report |
|---|---|
| ![New blog](docs/screenshots/create.png) | ![Word report](docs/screenshots/report.png) |

| Admin panel | Login |
|---|---|
| ![Admin panel](docs/screenshots/admin.png) | ![Login](docs/screenshots/login.png) |

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 25, Spring Boot 4, Spring Security 7, Spring Data JPA (Hibernate), Bean Validation |
| Views | Thymeleaf, custom CSS |
| Markdown | commonmark-java (with autolinks), HTML escaped and links sanitised |
| Database | MySQL (H2 for tests and the demo) |
| Build and CI | Maven (wrapper included), GitHub Actions |
| Deployment | Docker, Render |

## Running locally

### Quick start (no database setup)

```bash
git clone https://github.com/Ashutosh-Gupta84/Blog-Application.git
cd Blog-Application
SPRING_PROFILES_ACTIVE=demo ./mvnw spring-boot:run
```

Open http://localhost:8081 and log in as `demo` / `demo12345` (writer) or `admin` / `admin12345` (admin).

### With Docker (app + MySQL)

```bash
DB_PASSWORD=choose-a-password docker compose up --build
```

### With your own MySQL

**Prerequisites:** Java 25 and MySQL running on `localhost:3306`.

1. Create the database. The tables are created automatically on first run:
   ```sql
   CREATE DATABASE blogd;
   ```
2. Provide your database credentials as environment variables. They are not stored in the code:
   ```bash
   export DB_USERNAME=root          # optional, defaults to root
   export DB_PASSWORD=your-password
   export ADMIN_USERNAMES=yourname  # optional: these usernames get the ADMIN role
   ```
3. Start the app:
   ```bash
   ./mvnw spring-boot:run
   ```
4. Open http://localhost:8081/auth/signup, create an account, then log in.

## Pages

| URL | Method | Description |
|---|---|---|
| `/auth/signup` | GET / POST | Sign-up form |
| `/auth/login` | GET / POST | Login form (POST is handled by Spring Security) |
| `/logout` | POST | Log out |
| `/` | GET | Redirects to Explore |
| `/blogs/dashboard` | GET | Your blogs |
| `/blogs/explore?q=&page=` | GET | Everyone's blogs, with search and paging |
| `/blogs/{id}` | GET | Read a blog and its comments |
| `/blogs/{id}/like` | POST | Like or unlike a post |
| `/blogs/{id}/comments` | POST | Add a comment |
| `/blogs/{id}/comments/{commentId}/delete` | POST | Delete a comment (comment author, blog author or admin) |
| `/blogs/create` | GET / POST | Write a new blog |
| `/blogs/{id}/edit` | GET | Edit form (owner only) |
| `/blogs/{id}/update` | POST | Save changes (owner only) |
| `/blogs/{id}/delete` | POST | Delete a blog (owner only) |
| `/report` | GET | Your top 5 words |
| `/admin` | GET | Admin panel: all blogs and users (ADMIN only) |
| `/admin/blogs/{id}/delete` | POST | Remove any blog (ADMIN only) |

Every page except sign-up, login and `/actuator/health` requires you to be logged in.

## JSON API

Read-only, with HTTP Basic auth (any registered user):

```bash
curl -u demo:demo12345 "http://localhost:8081/api/posts?q=spring&page=0"
curl -u demo:demo12345 http://localhost:8081/api/posts/1
```

| URL | Description |
|---|---|
| `GET /api/posts?q=&page=` | Paged post summaries: title, author, date, excerpt, likes, comments |
| `GET /api/posts/{id}` | One post with its Markdown, rendered HTML, likes and comments |

## Tests

```bash
./mvnw verify   # uses an in-memory H2 database, so no MySQL is needed
```

`verify` also writes a JaCoCo coverage report to `target/site/jacoco/index.html` and fails the build if line
coverage drops below 80% (it is about 81% now). CI shows the numbers in the run summary.

## Architecture

```mermaid
flowchart LR
    U[Browser] -->|form login, CSRF| W[Web security chain]
    A[API client] -->|HTTP Basic| API[API security chain<br/>/api/**, read-only]
    W --> MVC[BlogController, AdminController,<br/>AuthController, ReportController]
    API --> PAC[PostApiController]
    MVC --> V[Thymeleaf templates]
    MVC --> S[BlogService, CommentService,<br/>LikeService, ReportService]
    PAC --> S
    MVC --> MD[MarkdownService<br/>commonmark, HTML escaped]
    PAC --> MD
    S --> R[(Spring Data JPA<br/>repositories)]
    R --> DB[(MySQL)]
```

## Project structure

```
src/main/java/com/ashutosh/blog
├── config/        SecurityConfig (login, BCrypt, roles), AdminBootstrap, DemoDataLoader
├── controllers/   Home, Auth, Blog, Report and Admin controllers
├── dto/           BlogRequest form object
├── entity/        User, Blog, Comment (JPA entities)
├── repository/    Spring Data repositories (search and paging queries)
└── service/       Business logic (auth, blogs, comments, report)
```

## Deploy

[`render.yaml`](render.yaml) deploys the Docker image to [Render](https://render.com) in demo mode:
**New > Blueprint**, pick this repository, and apply. The demo data resets on every restart.

> **Upgrading from an older version?** Earlier versions stored passwords in plain text.
> Those accounts can't log in any more. Sign up again, or clear the `users` table.

## License

[MIT](LICENSE)
