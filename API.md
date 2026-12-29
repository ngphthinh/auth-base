# Auth API

Base URL: `/api/v1/auth`

## Đăng ký

`POST /register` — trả về `201 Created`.

```json
{
  "email": "user@example.com",
  "password": "StrongPass1!",
  "fullName": "Example User"
}
```

## Đăng nhập

`POST /login`

```json
{
  "email": "user@example.com",
  "password": "StrongPass1!"
}
```

## Làm mới token

`POST /refresh-token`

```json
{
  "refreshToken": "your-refresh-token"
}
```

## Đăng xuất

`POST /logout`

```json
{
  "accessToken": "your-access-token",
  "refreshToken": "your-refresh-token"
}
```

## Đổi mật khẩu

`PATCH /change-password` — cần access token.

```http
Authorization: Bearer your-access-token
```

```json
{
  "oldPassword": "OldPass1!",
  "newPassword": "NewPass1!"
}
```

## Lấy người dùng hiện tại

`GET /me` — cần access token, không có request body.

```http
Authorization: Bearer your-access-token
```

## Yêu cầu đặt lại mật khẩu

`POST /forgot-password`

```json
{
  "email": "user@example.com"
}
```

API trả thông báo chung để không tiết lộ email có tài khoản hay không. Nếu tài khoản tồn tại, hệ thống gửi link đặt lại mật khẩu qua email.

## Đặt lại mật khẩu

`POST /reset-password`

```json
{
  "token": "token-from-reset-email",
  "newPassword": "NewPass1!"
}
```

Mật khẩu phải dài ít nhất 8 ký tự và có chữ hoa, chữ thường, chữ số, cùng ký tự đặc biệt.
