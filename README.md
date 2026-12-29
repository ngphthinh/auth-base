# Auth Base

Identity service nền tảng viết bằng Java 21 và Spring Boot 4.2.1. Dự án hiện tập trung vào đăng ký, đăng nhập, JWT, refresh token, đổi/đặt lại mật khẩu và dữ liệu RBAC. Các API nghiệp vụ phim, suất chiếu, đặt ghế, thanh toán và vé chưa được triển khai.

## Công nghệ

- Java 21, Maven
- Spring Boot Web MVC, Spring Security, Spring Data JPA
- PostgreSQL và Flyway
- Redis cho refresh token, blacklist và token reset mật khẩu
- Spring Mail cho email reset mật khẩu
- MapStruct, Lombok

## Chạy môi trường local

### Khởi động PostgreSQL và Redis

Cần Docker Compose cài sẵn:

```powershell
docker compose up -d postgres redis
docker compose ps
```

Compose dùng mặc định:

| Thành phần | Host | Port | Giá trị mặc định |
|---|---|---:|---|
| PostgreSQL | `localhost` | `5432` | database/user `auth_base`, password `auth_base_dev` |
| Redis | `localhost` | `6379` | không yêu cầu password |

Compose chỉ khởi động PostgreSQL và Redis, không khởi động ứng dụng Spring Boot.

### Chạy ứng dụng

`JWT_SECRET` phải có ít nhất 64 byte cho HS512. Ví dụ tạo secret tạm trong PowerShell hiện tại rồi chạy ứng dụng:

```powershell
$bytes = [byte[]]::new(64)
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)

mvn spring-boot:run
```

Ứng dụng mặc định chạy ở `http://localhost:8080/api`. Nếu chạy từ IDE, cấu hình `JWT_SECRET` trong Run Configuration trước khi start.

### Database migration và RBAC seed

Flyway tự chạy khi ứng dụng khởi động. Migration cấu hình trong `application.properties` tại `classpath:db/migration` và `classpath:migrations`. Migration RBAC tạo các bảng `roles`, `permissions`, `role_permissions`, liên kết `users.role` với role code và seed roles/permissions ban đầu.

Kiểm tra dữ liệu sau khi ứng dụng start:

```powershell
docker compose exec postgres psql -U auth_base -d auth_base -c "SELECT code FROM roles ORDER BY code;"
docker compose exec postgres psql -U auth_base -d auth_base -c "SELECT code FROM permissions ORDER BY code;"
```

## API xác thực hiện có

Base path: `/api/v1/auth`.

| Method | Path | Access |
|---|---|---|
| `POST` | `/register` | Public |
| `POST` | `/login` | Public |
| `POST` | `/refresh-token` | Public |
| `POST` | `/logout` | Public; access token và refresh token gửi trong body |
| `PATCH` | `/change-password` | Bearer access token |
| `GET` | `/me` | Bearer access token |
| `POST` | `/forgot-password` | Public |
| `POST` | `/reset-password` | Public; cần reset token từ email |

Request body và ví dụ response được ghi trong [API.md](API.md).

## RBAC

Các role được seed: `CUSTOMER`, `STAFF`, `ADMIN`. Quyền cụ thể và mapping endpoint nằm trong [RBAC.md](RBAC.md). JWT access token chứa role và các permission code trong claim `scope`; Spring Security dùng các giá trị đó làm authorities.

Các matcher cho `/v1/movies/**`, `/v1/schedules/**`, `/v1/rooms/*/seats`, booking, payment, ticket và admin hiện là cấu hình cho API dự kiến. Những controller nghiệp vụ này chưa có trong codebase. Guest là public access trong Spring Security, không phải một role lưu trong database.

Đăng ký mới luôn tạo tài khoản `CUSTOMER`. Hiện chưa có API quản trị role; có thể gán role cho tài khoản đã tồn tại bằng SQL:

```sql
UPDATE users
SET role = 'STAFF'
WHERE email = 'staff@example.com';
```

Role hợp lệ: `CUSTOMER`, `STAFF`, `ADMIN`.

## Cấu hình

Các thuộc tính có thể truyền qua environment variables:

| Biến | Mặc định | Mô tả |
|---|---|---|
| `JWT_SECRET` | Bắt buộc | Secret HS512, tối thiểu 64 byte |
| `JWT_EXPIRATION` | `900` | Thời hạn access token, giây |
| `JWT_REFRESHABLE_DURATION` | `604800` | Thời hạn refresh token, giây |
| `JWT_PASSWORD_RESET_DURATION` | `900` | Thời hạn reset token, giây |
| `DB_URL` | `jdbc:postgresql://localhost:5432/auth_base` | JDBC URL PostgreSQL |
| `DB_USERNAME` | `auth_base` | PostgreSQL username |
| `DB_PASSWORD` | `auth_base_dev` | PostgreSQL password |
| `REDIS_HOST` / `REDIS_PORT` | `localhost` / `6379` | Redis endpoint |
| `MAIL_HOST` / `MAIL_PORT` | `localhost` / `25` | SMTP endpoint |
| `APP_PASSWORD_RESET_URL` | `http://localhost:3000/reset-password` | URL frontend nhận reset token |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | Origin được phép qua CORS |

`.env.example` là file tham khảo cho biến môi trường. Maven chạy trực tiếp trên host không tự nạp file `.env`; hãy cấu hình biến trong terminal hoặc IDE.

## Kiểm thử

```powershell
mvn test
```

## Cấu trúc mã nguồn

- `controller`: REST endpoints xác thực
- `service`: xử lý auth, JWT, token và email
- `repository`: truy cập PostgreSQL
- `entity`: user, role và permission
- `dto`: request/response API
- `security`: Spring Security và JWT
- `exception`: exception và handler dùng chung
- `src/main/resources/db/migration`, `src/main/resources/migrations`: Flyway migrations
