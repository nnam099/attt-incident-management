# Hệ thống quản lý sự cố an toàn thông tin

Đồ án môn học **Phân tích và Thiết kế Hệ thống Thông tin** mô phỏng quy trình tiếp nhận, phân công, xử lý và theo dõi sự cố trong một trung tâm điều hành an toàn thông tin (SOC). Hệ thống tập trung vào quản lý vòng đời sự cố, phân quyền người dùng, theo dõi SLA và lưu vết thao tác.

## Chức năng chính

- Quản lý vòng đời sự cố qua các trạng thái `NEW`, `TRIAGE`, `INVESTIGATING`, `CONTAINED`, `RECOVERED`, `RESOLVED`, `CLOSED` và `REOPENED`.
- Phân quyền theo năm vai trò: `ADMIN`, `MANAGER`, `HELPDESK`, `ANALYST` và `REPORTER`.
- Helpdesk xác nhận danh mục, mức độ và hệ thống ảnh hưởng. Hồ sơ trùng được liên kết với hồ sơ gốc. Analyst xử lý theo checklist và Manager duyệt trước khi đóng.
- Theo dõi thời hạn tiếp nhận và giải quyết theo mức độ nghiêm trọng; gửi cảnh báo email khi bật cấu hình SMTP.
- Hồ sơ chờ duyệt và hồ sơ đã đóng chỉ đọc. Mỗi lượt mở lại có hạn xử lý và lịch sử cảnh báo riêng.
- Quản lý chỉ số thỏa hiệp (IoC), nhiệm vụ xử lý, bình luận và tệp đính kèm của từng sự cố.
- Dashboard thống kê SLA, trạng thái, mức độ nghiêm trọng và kết quả xử lý.
- Lưu nhật ký thao tác theo chuỗi băm để phát hiện thay đổi ngoài quy trình ứng dụng.
- Xuất danh sách sự cố sang Excel và PDF; cập nhật giao diện qua WebSocket.

## Công nghệ

### Backend

- Java 17, Spring Boot 3.3
- Spring Security, JWT và RBAC
- Spring Data JPA, PostgreSQL và Flyway
- WebSocket/STOMP
- Apache POI và OpenPDF

### Frontend

- React, TypeScript và Vite
- Ant Design
- Recharts
- Vitest và Oxlint

## Cấu hình và khởi chạy

### 1. Chuẩn bị biến môi trường

Sao chép `.env.example` thành `.env` và thay các giá trị `replace-with-...`. Tệp `.env` chứa bí mật cục bộ và không được commit.

Ở lần khởi tạo đầu tiên, đặt mật khẩu riêng cho tài khoản quản trị:

```dotenv
APP_BOOTSTRAP_ADMIN_ENABLED=true
APP_BOOTSTRAP_ADMIN_PASSWORD=<mật-khẩu-12-72-ký-tự-có-hoa-thường-số-đặc-biệt>
```

Sau khi đăng nhập thành công, đặt `APP_BOOTSTRAP_ADMIN_ENABLED=false` và khởi động lại backend. Quy trình khôi phục tài khoản được mô tả trong [Admin Recovery Runbook](docs/ADMIN_RECOVERY_RUNBOOK.md).

### 2. Khởi động backend và cơ sở dữ liệu

Yêu cầu JDK 17, Maven và PostgreSQL 15 trở lên. Có thể dùng Docker/Podman:

```bash
docker compose up -d postgres backend
```

Hoặc chạy backend trực tiếp; PostgreSQL trong Compose được publish tại cổng `5433`:

```bash
mvn spring-boot:run
```

### 3. Khởi động frontend

Yêu cầu Node.js 20.19+ hoặc 22.12+:

```bash
cd incident-frontend
npm ci
npm run dev
```

Frontend mặc định chạy tại `http://localhost:5173`; API chạy tại cổng `8080`. Khi dùng HTTP cục bộ, đặt `REFRESH_COOKIE_SECURE=false`. Khi triển khai qua HTTPS, đặt giá trị này thành `true`.

### 4. Tạo dữ liệu minh họa (tùy chọn)

```bash
SEED_USERNAME=admin SEED_PASSWORD='<mật-khẩu-admin>' node seed.mjs
unset SEED_PASSWORD
```

Tạo trước một tài khoản Analyst đang hoạt động để dữ liệu mẫu đi qua các bước điều tra và duyệt.

Để công cụ tạo dữ liệu mẫu đóng cả ca thật mức cao, truyền thêm `SEED_REVIEWER_USERNAME` và `SEED_REVIEWER_PASSWORD` của một Manager hoặc Admin khác người chạy seed. Nếu thiếu người duyệt riêng, các ca này dừng ở `RESOLVED`.

### Điều phối và bảo toàn hồ sơ

- Helpdesk xem ca `NEW`/`TRIAGE` cùng phòng ban với hồ sơ lúc tiếp nhận. Ca và Helpdesk cùng chưa gán phòng ban vào hàng chung. Reporter xem nội dung khai báo được lưu riêng, tiến độ và tệp thường do mình gửi. Khi nâng cấp dữ liệu cũ chưa có bản khai báo gốc, phần xem của Reporter hiển thị mã và tiến độ để tránh chia sẻ mô tả nội bộ.
- Đội xử lý có thể đăng ký tệp làm chứng cứ bằng nguồn và thời điểm thu thập. Hệ thống lưu SHA-256, kiểm tra khi tải và chặn thao tác gỡ từ ứng dụng. Với hồ sơ doanh nghiệp cần thêm lưu trữ bất biến ở hạ tầng và chính sách thời hạn giữ chứng cứ.
- Khi nghi tài khoản bị chiếm quyền, Admin dùng **Khóa khẩn cấp**. Tài khoản bị vô hiệu hóa, token hiện tại mất hiệu lực và các ca mở xuất hiện trong mục **Cần bàn giao**. Manager có thể trả ca đang chờ duyệt về điều tra để phân công lại.
- Đặt `APP_INCIDENT_ON_CALL_USERS` thành danh sách tên đăng nhập phân cách bằng dấu phẩy. Khi xác nhận hoặc nâng mức lên `CRITICAL`, hệ thống thông báo cho người trực được cấu hình, Analyst và chủ dịch vụ nếu có. Nếu chưa có người trực phù hợp, hệ thống báo Manager. Kênh email hoạt động khi bật SMTP. Mục **Ca leo thang** hiển thị yêu cầu đang chờ xác nhận.
- Manager chỉ định chủ dịch vụ từ bảng **Leo thang và khôi phục**. Chủ dịch vụ mở **Ca cần phối hợp** để xác nhận kết quả trước khi hồ sơ sang `RECOVERED`. Ca thật mức cao cần người duyệt khác người trình duyệt và một nhiệm vụ hậu kiểm có người phụ trách và hạn. Cấp quản lý theo dõi và bàn giao việc trong **Hàng hậu kiểm** sau khi hồ sơ đóng.

### Cài đặt SLA

Đây là chính sách mẫu cho đồ án. Có thể cấu hình số giờ xử lý theo mức độ bằng các biến `APP_SLA_RESOLVE_CRITICAL_HOURS`, `APP_SLA_RESOLVE_HIGH_HOURS`, `APP_SLA_RESOLVE_MEDIUM_HOURS` và `APP_SLA_RESOLVE_LOW_HOURS`. Mặc định lần lượt là 4, 24, 48 và 72 giờ. Hạn tiếp nhận ban đầu bằng một phần tư số giờ, làm tròn xuống và tối thiểu một giờ. Xác nhận lại mức độ cập nhật hạn xử lý tính từ đầu lượt hiện tại. Hạn tiếp nhận ban đầu được giữ nguyên.

Các mốc sự cố trong PostgreSQL dùng giờ nghiệp vụ `Asia/Ho_Chi_Minh`, cùng múi giờ của Dockerfile. API trả thời gian kèm offset và ưu tiên đầu vào có offset, ví dụ `2026-11-30T14:00:00+07:00`. Đầu vào cũ thiếu offset được hiểu theo giờ nghiệp vụ. Khi nâng cấp dữ liệu từng được ghi bởi JVM ở múi giờ khác, cần xác định múi giờ lịch sử trước khi dùng số liệu đó để báo cáo. Migration V11 giữ nguyên mốc cũ và không sửa payload đã băm của nhật ký.

## Kiểm thử trước khi bàn giao

Backend bắt buộc chạy bằng JDK 17:

```bash
JAVA_HOME=/path/to/jdk-17 mvn clean verify

cd incident-frontend
npm ci
npm test
npm run lint
npm audit --omit=dev --audit-level=high
npm run build
```

`mvn verify` chạy unit test, integration test với PostgreSQL Testcontainers và kiểm tra ngưỡng JaCoCo. Pipeline tương tự được cấu hình trong `.github/workflows/ci.yml`.

Có thể chạy cùng bộ test với PostgreSQL cục bộ bằng `INCIDENT_TEST_POSTGRES_URL`, `INCIDENT_TEST_POSTGRES_USER` và `INCIDENT_TEST_POSTGRES_PASSWORD`. Trỏ URL tới cơ sở dữ liệu trống trong một cụm thử nghiệm riêng mỗi lần chạy. Tài khoản cần quyền tạo cơ sở dữ liệu để chạy các bài test migration.

## Tài liệu

- [Báo cáo đồ án](docs/BAO_CAO_DO_AN.md)
- [Thiết kế đối tượng và nghiệp vụ](docs/THIET_KE_DOI_TUONG_VA_NGHIEP_VU.md)
- [Lược đồ cơ sở dữ liệu](docs/incident-management-schema.dbml)
- [Hướng dẫn khôi phục migration V4.1](docs/FLYWAY_V4_1_RECOVERY.md)

## Giới hạn hiện tại

- Playbook mẫu được khai báo trong mã nguồn. SLA cấu hình qua biến môi trường, chưa có màn hình quản trị riêng.
- Hệ thống chưa tích hợp trực tiếp với SIEM/IDS/EDR.
- Backend và frontend được triển khai riêng; repository chưa cung cấp reverse proxy hoặc image frontend dùng cho môi trường production.
- Phần kiểm thử giao diện hiện chủ yếu ở mức unit test, chưa có bộ E2E cho toàn bộ luồng người dùng.
