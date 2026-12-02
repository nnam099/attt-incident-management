# BỘ KHOA HỌC VÀ CÔNG NGHỆ
# HỌC VIỆN CÔNG NGHỆ BƯU CHÍNH VIỄN THÔNG

---

# BÁO CÁO ĐỒ ÁN MÔN HỌC

**MÔN HỌC:** Phân tích và Thiết kế Hệ thống Thông tin<br>
**ĐỀ TÀI:** Hệ thống Quản lý Sự cố An Toàn Thông Tin

**Giảng viên hướng dẫn:** Nguyễn Thị Bích Nguyên<br>
**Nhóm thực hiện:** Nhóm 14<br>
**Lớp môn học / Khóa:** D23CQAT01-N<br>

**Thực hiện bởi nhóm sinh viên, bao gồm:**

| STT | Họ và tên | MSSV | Lớp SV | Vai trò |
|:---:|---|:---:|:---:|:---:|
| 1 | Võ Nguyễn Nhật Nam | N23DCAT045 | D23CQAT01-N | Trưởng nhóm |
| 2 | Mai Tùng Dương | *[Cần bổ sung]* | D23CQAT01-N | Thành viên |
| 3 | Trần An Thuận | *[Cần bổ sung]* | D23CQAT01-N | Thành viên |

**TP.HCM, tháng 09/2026**

---

# MỤC LỤC

- [DANH SÁCH HÌNH, BẢNG](#danh-sách-hình-bảng)
- [DANH MỤC TỪ VIẾT TẮT](#danh-mục-từ-viết-tắt)
- [CHƯƠNG I. TỔNG QUAN](#chương-i-tổng-quan)
  - I. Giới thiệu đề tài
  - II. Mục tiêu của đề tài
  - III. Phạm vi áp dụng
  - IV. Nền tảng kỹ thuật
  - V. Cơ sở lý thuyết
- [CHƯƠNG II. PHÂN TÍCH NỘI DUNG, YÊU CẦU](#chương-ii-phân-tích-nội-dung-yêu-cầu)
  - I. Quy trình tiếp nhận và xử lý sự cố ATTT
  - II. Quy trình giám sát SLA và leo thang cảnh báo
  - III. Yêu cầu chức năng nghiệp vụ
  - IV. Yêu cầu chức năng hệ thống và yêu cầu chất lượng
- [CHƯƠNG III. PHÂN TÍCH THIẾT KẾ HỆ THỐNG](#chương-iii-phân-tích-thiết-kế-hệ-thống)
  - I. Sơ đồ Use Case
  - II. Sơ đồ trạng thái
  - III. Sơ đồ tuần tự
  - IV. Sơ đồ hoạt động
  - V. Sơ đồ lớp
  - VI. Thiết kế cơ sở dữ liệu
  - VII. Thiết kế giao diện
  - VIII. Thiết kế xử lý
- [CHƯƠNG IV. PHÁT TRIỂN / THỰC THI](#chương-iv-phát-triển--thực-thi)
- [CHƯƠNG V. TRIỂN KHAI](#chương-v-triển-khai)
- [CHƯƠNG VI. KẾT LUẬN](#chương-vi-kết-luận)
- [TÀI LIỆU THAM KHẢO](#tài-liệu-tham-khảo)

---

# DANH SÁCH HÌNH, BẢNG

| STT | Loại | Mô tả |
|---|---|---|
| Hình 3.1 | Sơ đồ | Use Case tổng quan hệ thống |
| Hình 3.2 | Sơ đồ | Trạng thái vòng đời sự cố |
| Hình 3.3 | Sơ đồ | Tuần tự — Khai báo và phân công sự cố |
| Hình 3.4 | Sơ đồ | Tuần tự — Chuyển trạng thái và đóng sự cố |
| Hình 3.5 | Sơ đồ | Hoạt động — Quy trình xử lý sự cố end-to-end |
| Hình 3.6 | Sơ đồ | Hoạt động — Giám sát SLA tự động |
| Hình 3.7 | Sơ đồ | Lớp (Class Diagram) |
| Hình 3.8 | Sơ đồ | ERD — Mô hình quan hệ thực thể |
| Hình 4.1 | Giao diện | Màn hình Đăng nhập |
| Hình 4.2 | Giao diện | Màn hình Dashboard điều hành |
| Hình 4.3 | Giao diện | Màn hình Danh sách sự cố |
| Hình 4.4 | Giao diện | Màn hình Chi tiết sự cố |
| Hình 4.5 | Giao diện | Màn hình Khai báo sự cố |
| Hình 4.6 | Giao diện | Màn hình Quản lý người dùng |
| Bảng 2.1 | Bảng | Chức năng của vai trò ADMIN |
| Bảng 2.2 | Bảng | Chức năng của vai trò MANAGER |
| Bảng 2.3 | Bảng | Chức năng của vai trò HELPDESK |
| Bảng 2.4 | Bảng | Chức năng của vai trò ANALYST |
| Bảng 2.5 | Bảng | Chức năng của vai trò REPORTER |
| Bảng 3.1 | Bảng | Cấu trúc 12 bảng dữ liệu |
| Bảng 5.1 | Bảng | Danh sách chức năng và mức độ hoàn thành |

---

# DANH MỤC TỪ VIẾT TẮT

| Viết tắt | Tiếng Anh | Ý nghĩa |
|---|---|---|
| ATTT | — | An Toàn Thông Tin |
| SOC | Security Operations Center | Trung tâm Điều hành An ninh Mạng |
| SLA | Service Level Agreement | Thỏa thuận Mức độ Dịch vụ (cam kết thời gian xử lý) |
| MTTA | Mean Time To Acknowledge | Thời gian trung bình tiếp nhận sự cố |
| MTTR | Mean Time To Resolve | Thời gian trung bình giải quyết sự cố |
| IoC | Indicator of Compromise | Chỉ số Thỏa hiệp (dấu vết kẻ tấn công) |
| RBAC | Role-Based Access Control | Kiểm soát truy cập dựa trên vai trò |
| JWT | JSON Web Token | Chuẩn xác thực không trạng thái |
| NIST | National Institute of Standards and Technology | Viện Tiêu chuẩn và Công nghệ Quốc gia Hoa Kỳ |
| SANS | SysAdmin, Audit, Network, Security | Tổ chức đào tạo An ninh mạng quốc tế |
| ERD | Entity Relationship Diagram | Sơ đồ quan hệ thực thể |
| API | Application Programming Interface | Giao diện lập trình ứng dụng |
| REST | Representational State Transfer | Kiến trúc API tiêu chuẩn web |
| CRUD | Create, Read, Update, Delete | Các thao tác cơ bản trên dữ liệu |

---

# CHƯƠNG I. TỔNG QUAN

## I. Giới thiệu đề tài

Quản lý sự cố ATTT cần một quy trình thống nhất để ghi nhận, phân loại, phân công, xử lý và lưu vết. Nếu thông tin được quản lý rời rạc qua email hoặc bảng tính, người phụ trách khó theo dõi thời hạn xử lý, lịch sử thay đổi và trách nhiệm của từng vai trò.

Đề tài xây dựng một ứng dụng web mô phỏng một phần quy trình quản lý sự cố tại Trung tâm Điều hành An ninh (Security Operations Center — SOC), bao gồm:

- **Tiếp nhận sự cố** từ nhân viên hoặc hệ thống giám sát tự động
- **Phân loại và phân công** sự cố đến chuyên viên phân tích phù hợp
- **Điều tra, thu thập chứng cứ** (IoC tracking, playbook tasks)
- **Theo dõi SLA** (thời gian cam kết xử lý) với cảnh báo tự động qua email
- **Đóng sự cố** với kết luận phân loại (True Positive / False Positive)
- **Kiểm tra tính toàn vẹn nhật ký** — các bản ghi thao tác được liên kết bằng chuỗi băm

## II. Mục tiêu của đề tài

1. Xây dựng hệ thống quản lý vòng đời sự cố ATTT có tham khảo quy trình ứng phó sự cố của NIST và SANS
2. Cung cấp Dashboard điều hành thời gian thực cho đội SOC
3. Tự động tính toán và giám sát SLA theo mức độ nghiêm trọng
4. Triển khai nhật ký dạng tamper-evident để phát hiện thay đổi không nhất quán trong chuỗi bản ghi
5. Hỗ trợ phân quyền RBAC cho 5 vai trò trong phạm vi bài toán
6. Mã hóa dữ liệu nhạy cảm (AES-GCM 256-bit) trong cơ sở dữ liệu

## III. Phạm vi áp dụng

- **Đối tượng sử dụng:** Đội ngũ SOC bao gồm Quản trị viên (Admin), Quản lý (Manager), Cán bộ tiếp nhận (Helpdesk), Chuyên viên phân tích (Analyst), Người dùng cuối khai báo sự cố (Reporter)
- **Quy mô:** Hệ thống web nội bộ doanh nghiệp, có thể mở rộng thành SaaS
- **Môi trường triển khai:** Docker container, hỗ trợ cả môi trường development và production

## IV. Nền tảng kỹ thuật

### Backend
| Công nghệ | Phiên bản | Vai trò |
|---|---|---|
| Java | 17 | Ngôn ngữ lập trình chính |
| Spring Boot | 3.3.2 | Framework backend |
| Spring Security | — | Xác thực JWT + phân quyền RBAC |
| Spring Data JPA | — | ORM truy vấn cơ sở dữ liệu |
| Spring WebSocket | — | Cập nhật real-time |
| PostgreSQL | 16 | Hệ quản trị CSDL quan hệ |
| Flyway | — | Migration cơ sở dữ liệu tự động |
| Apache POI | 5.2.5 | Xuất file Excel (.xlsx) |
| OpenPDF | 1.3.36 | Xuất file PDF |

### Frontend
| Công nghệ | Phiên bản | Vai trò |
|---|---|---|
| React | — | Thư viện UI |
| TypeScript | — | Ngôn ngữ lập trình frontend |
| Vite | — | Build tool nhanh |
| Ant Design | v6 | Thư viện component UI |
| Recharts | — | Biểu đồ tương tác |

### DevOps
| Công nghệ | Vai trò |
|---|---|
| Docker + Docker Compose | Container hóa và triển khai |
| pgAdmin | Quản trị cơ sở dữ liệu |

## V. Cơ sở lý thuyết

### 1. Tài liệu tham khảo về quy trình ứng phó sự cố

Luồng nghiệp vụ của đồ án được xây dựng từ mô hình bốn giai đoạn trong NIST SP 800-61 Rev. 2:

1. **Preparation** (Chuẩn bị): Xây dựng đội SOC, playbook, công cụ giám sát
2. **Detection & Analysis** (Phát hiện & Phân tích): Tiếp nhận cảnh báo, xác nhận True/False Positive
3. **Containment, Eradication & Recovery** (Ngăn chặn, Loại trừ & Khôi phục): Cô lập hệ thống bị ảnh hưởng, diệt mã độc, khôi phục dịch vụ
4. **Post-Incident Activity** (Hoạt động sau sự cố): Viết báo cáo post-mortem, rút bài học kinh nghiệm

Hệ thống ánh xạ các giai đoạn này thành 8 trạng thái: `NEW → TRIAGE → INVESTIGATING → CONTAINED → RECOVERED → RESOLVED → CLOSED` và `REOPENED`. Đây là mô hình nghiệp vụ do nhóm xây dựng cho phạm vi đồ án, không phải chứng nhận tuân thủ của NIST.

NIST SP 800-61 Rev. 3 được công bố tháng 04/2025 và thay thế Rev. 2. Rev. 3 đặt hoạt động ứng phó sự cố trong sáu chức năng của Cybersecurity Framework 2.0. Vì vậy, báo cáo giữ Rev. 2 để giải thích nguồn gốc luồng trạng thái đã triển khai, đồng thời sử dụng Rev. 3 làm tài liệu tham khảo hiện hành.

### 2. SLA (Service Level Agreement) trong SOC

Trong phạm vi đồ án, SLA quy định thời hạn mục tiêu cho hai mốc xử lý. MTTA và MTTR trên dashboard là giá trị trung bình đo từ dữ liệu thực tế, không phải bản thân thời hạn SLA:

- **Ack SLA:** Thời gian tối đa từ khi sự cố được tạo đến khi được tiếp nhận; MTTA là thời gian tiếp nhận trung bình đo được
- **Resolve SLA:** Hạn xử lý kỹ thuật tính từ đầu lượt xử lý. Mở lại tạo lượt mới với hạn riêng. MTTR đo từ đầu lượt đến lúc hoàn tất kỹ thuật, chọn mẫu theo ngày hoàn tất trong kỳ.

Cấu hình SLA mặc định của đồ án:
```
Resolve SLA = SLA_HOURS[severity]    // CRITICAL=4h, HIGH=24h, MEDIUM=48h, LOW=72h
Ack SLA     = max(1, Resolve ÷ 4)   // CRITICAL=1h, HIGH=6h, MEDIUM=12h, LOW=18h
```

### 3. IoC (Indicator of Compromise) — Chỉ số Thỏa hiệp

IoC là các dấu hiệu kỹ thuật cho thấy hệ thống đã bị xâm nhập. Hệ thống hỗ trợ 7 loại IoC: IPv4, Domain, URL, MD5 Hash, SHA256 Hash, Email Address, File Path.

### 4. RBAC (Role-Based Access Control) — Kiểm soát truy cập dựa trên vai trò

Hệ thống phân quyền theo mô hình SOC tiered:
- **Tier 0 (Reporter):** Người dùng cuối khai báo sự cố
- **Tier 1 (Helpdesk):** Cán bộ tiếp nhận, phân loại sơ bộ, phân công
- **Tier 2 (Analyst):** Chuyên viên phân tích, điều tra, xử lý kỹ thuật
- **Manager:** Quản lý, phê duyệt, đóng sự cố
- **Admin:** Quản trị toàn hệ thống

### 5. Nhật ký kiểm toán có khả năng phát hiện sửa đổi

Mỗi hành động trên sự cố tạo một bản ghi log có giá trị băm SHA-256 liên kết với bản ghi trước. Chức năng kiểm tra toàn vẹn có thể phát hiện khi nội dung hoặc thứ tự bản ghi trong chuỗi không còn nhất quán. Cơ chế này không thay thế chữ ký số, kho lưu trữ WORM hoặc kiểm soát truy cập ở tầng cơ sở dữ liệu.

---

# CHƯƠNG II. PHÂN TÍCH NỘI DUNG, YÊU CẦU

## I. Quy trình tiếp nhận và xử lý sự cố ATTT

### 1. Mô tả quy trình

Quy trình xử lý sự cố ATTT tuân theo luồng trạng thái nghiêm ngặt, đảm bảo mọi sự cố đều được xử lý đúng trình tự:

```
NEW → TRIAGE → INVESTIGATING → CONTAINED → RECOVERED → RESOLVED → CLOSED
                                                                      ↓
                                    TRIAGE / INVESTIGATING ← REOPENED ←
```

### 2. Chi tiết từng bước

| Bước | Trạng thái | Người thực hiện | Mô tả |
|---|---|---|---|
| 1 | **NEW** | Reporter | Nhân viên phát hiện sự cố → Đăng nhập hệ thống → Điền form khai báo (tiêu đề, mô tả, loại, mức độ, hệ thống ảnh hưởng) |
| 2 | **TRIAGE** | Helpdesk | Tiếp nhận sự cố → Xác nhận True/False Positive → Phân công cho Analyst phù hợp |
| 3 | **INVESTIGATING** | Analyst | Điều tra nguyên nhân → Thu thập IoC (IP, hash, domain) → Thực hiện playbook tasks |
| 4 | **CONTAINED** | Analyst | Ngăn chặn sự cố lan rộng (block IP, cô lập máy tính, vô hiệu hóa tài khoản) |
| 5 | **RECOVERED** | Analyst | Khôi phục hệ thống bị ảnh hưởng (restore backup, cài lại OS, cấp lại credentials) |
| 6 | **RESOLVED** | Analyst | Viết báo cáo Post-mortem → Upload chứng cứ đính kèm → Đề xuất cải thiện |
| 7 | **CLOSED** | Manager | Xem xét toàn bộ log, IoC, tasks → Đánh giá Resolution Type → Phê duyệt đóng sự cố |

### 3. Tự động hóa khi tạo sự cố

Khi sự cố được khai báo, hệ thống tự động thực hiện:
- Sinh mã sự cố duy nhất: `INC-{năm}-{số tự tăng 6 chữ số}` (VD: `INC-2026-000042`)
- Tính SLA Ack và SLA Resolve dựa trên mức độ nghiêm trọng
- Khi xác nhận danh mục và mức độ, hệ thống gắn checklist bắt buộc. Mức do người báo cáo cung cấp được lưu riêng.
- Gửi email xác nhận cho người báo cáo
- Gửi email thông báo cho đội Helpdesk
- Cập nhật Dashboard real-time qua WebSocket

## II. Quy trình giám sát SLA và leo thang cảnh báo

### 1. Mô tả quy trình

Hệ thống chạy một tác vụ nền (`SlaMonitorJob`) **quét mỗi 15 phút**, kiểm tra tất cả sự cố đang mở:

### 2. Chi tiết thời gian cảnh báo theo mức độ

**CRITICAL (Mức nghiêm trọng nhất):**

| Cảnh báo | Thời hạn | Gửi email lúc | Người nhận |
|---|---|---|---|
| ACK_WARNING | T + 1h | Ngay khi phát hiện | Analyst + Helpdesk |
| ACK_BREACHED | T + 1h | T + 1h | Analyst + Helpdesk + **Manager** |
| RESOLVE_WARNING | T + 4h | T + 2h | Analyst |
| RESOLVE_BREACHED | T + 4h | T + 4h | Analyst + **Manager** |

**HIGH:**

| Cảnh báo | Thời hạn | Gửi email lúc | Người nhận |
|---|---|---|---|
| ACK_WARNING | T + 6h | T + 4h | Analyst + Helpdesk |
| ACK_BREACHED | T + 6h | T + 6h | Analyst + Helpdesk + **Manager** |
| RESOLVE_WARNING | T + 24h | T + 22h | Analyst |
| RESOLVE_BREACHED | T + 24h | T + 24h | Analyst + **Manager** |

**MEDIUM:**

| Cảnh báo | Thời hạn | Gửi email lúc | Người nhận |
|---|---|---|---|
| ACK_WARNING | T + 12h | T + 10h | Analyst + Helpdesk |
| ACK_BREACHED | T + 12h | T + 12h | Analyst + Helpdesk + **Manager** |
| RESOLVE_WARNING | T + 48h | T + 46h | Analyst |
| RESOLVE_BREACHED | T + 48h | T + 48h | Analyst + **Manager** |

**LOW:**

| Cảnh báo | Thời hạn | Gửi email lúc | Người nhận |
|---|---|---|---|
| ACK_WARNING | T + 18h | T + 16h | Analyst + Helpdesk |
| ACK_BREACHED | T + 18h | T + 18h | Analyst + Helpdesk + **Manager** |
| RESOLVE_WARNING | T + 72h | T + 70h | Analyst |
| RESOLVE_BREACHED | T + 72h | T + 72h | Analyst + **Manager** |

### 3. Cơ chế chống spam

Bảng `sla_alert_history` dùng khóa `UNIQUE(incident_id, cycle_number, alert_type, recipient_key)` để ghi nhận gửi thành công theo lượt và người nhận. Người nhận gặp lỗi SMTP có thể được thử lại. Cảnh báo tiếp nhận áp dụng cho lượt đầu.

## III. Yêu cầu chức năng nghiệp vụ

### Bảng 2.1 — Chức năng của vai trò ADMIN (Quản trị viên hệ thống)

| STT | Công việc | Loại | Quy định / Công thức liên quan | Ghi chú |
|---|---|---|---|---|
| 1 | Đăng nhập | Tra cứu | Bắt buộc có tài khoản; khóa tài khoản sau 5 lần sai và khóa IP cục bộ sau 10 lần sai trong 15 phút | |
| 2 | Đăng xuất | Xử lý | Thu hồi Refresh Token; Xóa cookie xác thực | |
| 3 | Tạo tài khoản người dùng | Lưu trữ | Username và email duy nhất; Mật khẩu 12-72 ký tự (chứa hoa, thường, số, đặc biệt); Gán 1+ vai trò | |
| 4 | Xem danh sách người dùng | Trích xuất | Hỗ trợ phân trang, tìm kiếm theo tên/email | |
| 5 | Cập nhật thông tin người dùng | Cập nhật | Sửa tên, email, phòng ban, vai trò | |
| 6 | Vô hiệu hóa / Kích hoạt tài khoản | Cập nhật | Không được tự vô hiệu hóa chính mình | Soft delete |
| 7 | Buộc đổi mật khẩu người dùng | Cập nhật | Mật khẩu mới phải tuân thủ chính sách bảo mật | |
| 8 | Mở khóa tài khoản bị khóa | Cập nhật | Reset `failed_login_attempts` về 0; Xóa `account_locked_until` | |
| 9 | Thu hồi phiên đăng nhập (Revoke All Sessions) | Xử lý | Tăng `token_version` → toàn bộ JWT cũ hết hiệu lực | |
| 10 | Xem / Chuyển trạng thái bất kỳ sự cố | Toàn quyền | Không bị ràng buộc phân quyền trạng thái | |
| 11 | Phân công sự cố cho Analyst | Xử lý | Chỉ phân công cho tài khoản ANALYST đang hoạt động | |
| 12 | Xem Dashboard thống kê | Trích xuất | Tổng sự cố, phân bổ severity/status, SLA compliance rate | |
| 13 | Xuất báo cáo Excel / PDF | Trích xuất | Toàn bộ danh sách sự cố | |

### Bảng 2.2 — Chức năng của vai trò MANAGER (Quản lý / Trưởng nhóm ATTT)

| STT | Công việc | Loại | Quy định / Công thức liên quan | Ghi chú |
|---|---|---|---|---|
| 1 | Đăng nhập / Đăng xuất | Tra cứu / Xử lý | Như ADMIN | |
| 2 | Xem tất cả sự cố | Trích xuất | Không bị giới hạn phạm vi | |
| 3 | Phân công sự cố | Xử lý | Phân công cho Analyst bất kỳ, ở bất kỳ trạng thái nào | |
| 4 | Chuyển trạng thái bất kỳ | Cập nhật | Toàn quyền chuyển trạng thái (giống ADMIN) | |
| 5 | Đóng sự cố (CLOSED) | Cập nhật | Chọn kết luận, ghi lý do, tác động và RCA hoặc lý do miễn RCA. Ca thật mức cao cần ghi hậu kiểm | Phê duyệt |
| 6 | Tái mở sự cố (REOPENED) | Cập nhật | Nhập lý do, lưu lịch sử lượt cũ và tạo hạn xử lý mới | |
| 7 | Xem Dashboard thống kê | Trích xuất | SLA Compliance Rate, Resolution Breakdown, MTTR theo severity | |
| 8 | Xuất báo cáo Excel / PDF | Trích xuất | Toàn bộ danh sách sự cố | |
| 9 | Xem Audit Log toàn bộ | Trích xuất | Timeline mọi thao tác trên sự cố | |
| 10 | Nhận email leo thang SLA | Tự động | Khi sự cố ACK_BREACHED hoặc RESOLVE_BREACHED | |

### Bảng 2.3 — Chức năng của vai trò HELPDESK (Cán bộ tiếp nhận sự cố)

| STT | Công việc | Loại | Quy định / Công thức liên quan | Ghi chú |
|---|---|---|---|---|
| 1 | Đăng nhập / Đăng xuất | Tra cứu / Xử lý | Như trên | |
| 2 | Xem tất cả sự cố | Trích xuất | Xem được mọi sự cố (không bị giới hạn) | Tier 1 |
| 3 | Tiếp nhận và xác nhận phân loại | Cập nhật | Xác nhận danh mục, mức độ, hệ thống ảnh hưởng, căn cứ và hồ sơ gốc nếu trùng | SLA Ack |
| 4 | Phân công sự cố | Xử lý | Chỉ phân công sự cố ở trạng thái NEW hoặc TRIAGE; Chỉ phân công cho tài khoản ANALYST đang hoạt động | |
| 5 | Nhận email thông báo sự cố mới | Tự động | Khi có sự cố mới được khai báo | |
| 6 | Nhận email cảnh báo SLA Ack | Tự động | Khi sự cố sắp/đã quá hạn tiếp nhận | |
| 7 | Không được chuyển trạng thái khác | Hạn chế | HELPDESK chỉ có quyền: NEW → TRIAGE | |

### Bảng 2.4 — Chức năng của vai trò ANALYST (Chuyên viên phân tích sự cố)

| STT | Công việc | Loại | Quy định / Công thức liên quan | Ghi chú |
|---|---|---|---|---|
| 1 | Đăng nhập / Đăng xuất | Tra cứu / Xử lý | Như trên | |
| 2 | Xem sự cố được gán cho mình | Trích xuất | Chỉ xem được sự cố mà `assigned_to = user.id` | Phân quyền |
| 3 | Chuyển trạng thái sự cố | Cập nhật | Chỉ cho sự cố mình được gán; Tuân thủ luồng trạng thái hợp lệ | |
| 4 | Bắt đầu điều tra (TRIAGE → INVESTIGATING) | Cập nhật | Ghi nhận `acknowledgedAt` nếu chưa có | |
| 5 | Ngăn chặn (INVESTIGATING → CONTAINED) | Cập nhật | Có thể ghi chú biện pháp ngăn chặn | |
| 6 | Khôi phục (CONTAINED → RECOVERED) | Cập nhật | Ghi nhận các hành động khôi phục | |
| 7 | Giải quyết (RECOVERED → RESOLVED) | Cập nhật | Có thể ghi chú kết quả xử lý | |
| 8 | Thêm IoC (Indicator of Compromise) | Lưu trữ | Chọn loại (IPV4, DOMAIN, SHA256_HASH, ...); Nhập giá trị + mô tả | |
| 9 | Xóa IoC | Cập nhật | Soft delete: chuyển status ACTIVE → REMOVED; Ghi `removed_by` và `removed_at` | Bảo toàn chứng cứ |
| 10 | Thêm Task (nhiệm vụ ứng phó) | Lưu trữ | Tạo nhiệm vụ con cho sự cố | |
| 11 | Đánh dấu hoàn thành / bỏ hoàn thành Task | Cập nhật | Toggle trạng thái; Ghi `completed_by` và `completed_at` | |
| 12 | Thêm bình luận (Comment) | Lưu trữ | Ghi nhận tiến trình điều tra; Lưu dạng audit log | |
| 13 | Upload tệp đính kèm | Lưu trữ | Hỗ trợ nhiều định dạng; Giới hạn dung lượng | Chứng cứ |
| 14 | Cập nhật thông tin sự cố | Cập nhật | Sửa tiêu đề, mô tả (chỉ sự cố mình xử lý) | |
| 15 | Nhận thông báo assignment real-time | Tự động | WebSocket push khi được gán sự cố mới | |
| 16 | Nhận email cảnh báo SLA | Tự động | Warning + Breached cho sự cố mình xử lý | |

### Bảng 2.5 — Chức năng của vai trò REPORTER (Người khai báo sự cố)

| STT | Công việc | Loại | Quy định / Công thức liên quan | Ghi chú |
|---|---|---|---|---|
| 1 | Đăng nhập / Đăng xuất | Tra cứu / Xử lý | Như trên | |
| 2 | Khai báo sự cố mới | Lưu trữ | Bắt buộc: Tiêu đề, Loại sự cố, Hệ thống ảnh hưởng; Tùy chọn: Mô tả, Mức độ, Thời điểm phát hiện | |
| 3 | Xem sự cố mình đã khai báo | Trích xuất | Chỉ xem được sự cố mà `reported_by = user.id` | Phân quyền |
| 4 | Nhận email xác nhận | Tự động | Sau khi khai báo sự cố thành công | |
| 5 | Đổi mật khẩu cá nhân | Cập nhật | Mật khẩu mới tuân thủ chính sách bảo mật | |
| 6 | Không được chuyển trạng thái | Hạn chế | Reporter không có quyền xử lý sự cố | |
| 7 | Không được phân công | Hạn chế | Reporter không có quyền phân công | |

## IV. Yêu cầu chức năng hệ thống và yêu cầu chất lượng

### 1. Yêu cầu chức năng hệ thống

| STT | Yêu cầu | Mô tả |
|---|---|---|
| 1 | Xác thực JWT | Access Token (15 phút) + Refresh Token (7 ngày, lưu HttpOnly Cookie) |
| 2 | Xoay vòng Refresh Token | Mỗi lần refresh → sinh token mới, thu hồi token cũ (Rotation) |
| 3 | Chống brute-force | Khóa tài khoản sau 5 lần đăng nhập sai; Khóa IP sau 10 lần sai |
| 4 | Phân quyền RBAC | Middleware kiểm tra vai trò trước mỗi API endpoint |
| 5 | WebSocket | Phát tín hiệu để giao diện tải lại dữ liệu và nhận thông báo phân công |
| 6 | Mã hóa dữ liệu nhạy cảm | Description sự cố mã hóa AES-GCM 256-bit khi lưu DB |
| 7 | Migration tự động | Flyway quản lý version CSDL, rollback an toàn |
| 8 | Email notification | Gửi thông báo qua SMTP cho các sự kiện quan trọng |

### 2. Yêu cầu chất lượng

| STT | Tiêu chí | Mô tả |
|---|---|---|
| 1 | **Hiệu năng** | API response < 500ms; Dashboard load < 2 giây |
| 2 | **Bảo mật** | Không lộ thông tin lỗi xác thực (generic error message); CORS whitelist |
| 3 | **Khả dụng** | Hỗ trợ container hóa Docker; Health check endpoint (`/actuator/health`) |
| 4 | **Khả mở rộng** | Kiến trúc tách biệt Backend/Frontend; RESTful API chuẩn |
| 5 | **Tính toàn vẹn** | Hash chain hỗ trợ phát hiện nhật ký không còn nhất quán |
| 6 | **Giao diện** | Hỗ trợ giao diện sáng/tối và bố cục thích ứng với kích thước màn hình |

---

# CHƯƠNG III. PHÂN TÍCH THIẾT KẾ HỆ THỐNG

## I. Sơ đồ Use Case

```mermaid
graph TB
    subgraph "Hệ thống Quản lý Sự cố ATTT"
        UC1["Đăng nhập / Đăng xuất"]
        UC2["Khai báo sự cố"]
        UC3["Xem danh sách sự cố"]
        UC4["Xem chi tiết sự cố"]
        UC5["Tiếp nhận sự cố (NEW→TRIAGE)"]
        UC6["Phân công sự cố"]
        UC7["Chuyển trạng thái sự cố"]
        UC8["Thêm / Xóa IoC"]
        UC9["Thêm / Hoàn thành Task"]
        UC10["Thêm bình luận"]
        UC11["Upload tệp đính kèm"]
        UC12["Đóng sự cố (CLOSED)"]
        UC13["Tái mở sự cố (REOPENED)"]
        UC14["Xem Dashboard"]
        UC15["Xuất báo cáo Excel/PDF"]
        UC16["Quản lý người dùng"]
        UC17["Giám sát SLA tự động"]
    end

    REPORTER((Reporter))
    HELPDESK((Helpdesk))
    ANALYST((Analyst))
    MANAGER((Manager))
    ADMIN((Admin))
    SYSTEM((Hệ thống))

    REPORTER --> UC1
    REPORTER --> UC2
    REPORTER --> UC3
    REPORTER --> UC4

    HELPDESK --> UC1
    HELPDESK --> UC3
    HELPDESK --> UC4
    HELPDESK --> UC5
    HELPDESK --> UC6

    ANALYST --> UC1
    ANALYST --> UC3
    ANALYST --> UC4
    ANALYST --> UC7
    ANALYST --> UC8
    ANALYST --> UC9
    ANALYST --> UC10
    ANALYST --> UC11

    MANAGER --> UC1
    MANAGER --> UC3
    MANAGER --> UC4
    MANAGER --> UC6
    MANAGER --> UC7
    MANAGER --> UC12
    MANAGER --> UC13
    MANAGER --> UC14
    MANAGER --> UC15

    ADMIN --> UC1
    ADMIN --> UC16
    ADMIN --> UC14
    ADMIN --> UC15
    ADMIN --> UC7
    ADMIN --> UC6

    SYSTEM --> UC17
```

## II. Sơ đồ trạng thái

*(Hình 3.2 — Sơ đồ trạng thái vòng đời sự cố)*

```mermaid
stateDiagram-v2
    [*] --> NEW: Reporter khai báo
    NEW --> TRIAGE: Helpdesk tiếp nhận
    NEW --> CLOSED: Đóng ngay (False Positive)

    TRIAGE --> INVESTIGATING: Analyst bắt đầu điều tra
    TRIAGE --> CLOSED: Đóng (False Positive)

    INVESTIGATING --> CONTAINED: Ngăn chặn thành công
    INVESTIGATING --> RECOVERED: Bỏ qua bước ngăn chặn
    INVESTIGATING --> RESOLVED: Giải quyết trực tiếp

    CONTAINED --> RECOVERED: Khôi phục hệ thống
    CONTAINED --> INVESTIGATING: Quay lại điều tra

    RECOVERED --> RESOLVED: Viết Post-mortem
    RECOVERED --> INVESTIGATING: Quay lại điều tra

    RESOLVED --> CLOSED: Manager phê duyệt
    RESOLVED --> INVESTIGATING: Chưa đạt, điều tra lại

    CLOSED --> REOPENED: Phát hiện lại vấn đề
    REOPENED --> INVESTIGATING: Điều tra lại
    REOPENED --> TRIAGE: Phân loại lại
```

## III. Sơ đồ tuần tự

### Sơ đồ 3.3 — Khai báo và phân công sự cố

```mermaid
sequenceDiagram
    actor Reporter
    actor Helpdesk
    actor Analyst
    participant Frontend
    participant API as Backend API
    participant DB as PostgreSQL
    participant Mail as Email Service
    participant WS as WebSocket

    Reporter->>Frontend: Điền form khai báo sự cố
    Frontend->>API: POST /api/incidents
    API->>DB: Sinh mã INC-YYYY-XXXXXX
    API->>DB: Tính SLA (ack_due_at, resolve_due_at)
    API->>DB: INSERT incidents + incident_tasks
    API->>DB: INSERT incident_logs (CREATE)
    API->>Mail: Gửi email xác nhận cho Reporter
    API->>Mail: Gửi email thông báo cho Helpdesk
    API->>WS: Broadcast cập nhật Dashboard
    API-->>Frontend: 200 OK + IncidentResponse

    Helpdesk->>Frontend: Xem sự cố mới
    Helpdesk->>Frontend: Chuyển NEW → TRIAGE
    Frontend->>API: PATCH /api/incidents/{id}/status
    API->>DB: UPDATE status, acknowledgedAt
    API->>DB: INSERT incident_logs (STATUS_CHANGE)
    API-->>Frontend: 200 OK

    Helpdesk->>Frontend: Phân công cho Analyst
    Frontend->>API: PATCH /api/incidents/{id}/assign
    API->>DB: UPDATE assigned_to
    API->>DB: INSERT incident_logs (ASSIGNMENT)
    API->>WS: Thông báo cho Analyst
    API-->>Frontend: 200 OK
```

### Sơ đồ 3.4 — Chuyển trạng thái và đóng sự cố

```mermaid
sequenceDiagram
    actor Analyst
    actor Manager
    participant Frontend
    participant API as Backend API
    participant DB as PostgreSQL

    Analyst->>Frontend: Chuyển INVESTIGATING → CONTAINED
    Frontend->>API: PATCH /api/incidents/{id}/status
    API->>API: Validate transition (StatusTransitionValidator)
    API->>API: Kiểm tra quyền (enforceStatusChangePermission)
    API->>DB: UPDATE status
    API->>DB: INSERT incident_logs
    API-->>Frontend: 200 OK

    Note over Analyst: Tiếp tục: CONTAINED → RECOVERED → RESOLVED

    Analyst->>Frontend: Hoàn thành nhiệm vụ bắt buộc và trình duyệt kèm tóm tắt
    Frontend->>API: PATCH /api/incidents/{id}/status
    API->>DB: UPDATE status, resolved_at
    API-->>Frontend: 200 OK

    Manager->>Frontend: Xem xét và đóng sự cố
    Frontend->>API: PATCH /api/incidents/{id}/status
    Note right of API: Kiểm tra kết luận, tác động, RCA và hậu kiểm
    API->>DB: UPDATE status, closed_at, resolution_type
    API->>DB: INSERT incident_logs (STATUS_CHANGE và CLOSURE_REVIEW)
    API-->>Frontend: 200 OK
```

## IV. Sơ đồ hoạt động

### Sơ đồ 3.5 — Quy trình xử lý sự cố end-to-end

```mermaid
flowchart TD
    A([Bắt đầu]) --> B[Reporter đăng nhập]
    B --> C[Điền form khai báo sự cố]
    C --> D{Hệ thống validate dữ liệu}
    D -->|Không hợp lệ| C
    D -->|Hợp lệ| E[Tạo sự cố NEW và tính SLA ban đầu]
    E --> F[Gửi email xác nhận + Thông báo Helpdesk]
    F --> G[Helpdesk xác nhận TRIAGE và hệ thống gắn checklist]
    G --> H{Cần điều tra?}
    H -->|Không| I[Manager quyết định kết luận sàng lọc và đóng]
    H -->|Có| J[Phân công Analyst đang hoạt động]
    J --> K[Analyst điều tra]
    K --> L[Thu thập IoC + Hoàn thành Tasks]
    L --> M[Ngăn chặn - CONTAINED]
    M --> N[Khôi phục - RECOVERED]
    N --> O[Trình duyệt RESOLVED kèm tóm tắt]
    O --> P[Manager xem xét]
    P --> Q{Phê duyệt?}
    Q -->|Chưa đạt| K
    Q -->|Đạt| R[Đóng sự cố - CLOSED]
    I --> S([Kết thúc])
    R --> S
```

### Sơ đồ 3.6 — Giám sát SLA tự động

```mermaid
flowchart TD
    A([Mỗi 15 phút]) --> B[SlaMonitorJob khởi chạy]
    B --> C{Acquire scheduler lock?}
    C -->|Không| D[Bỏ qua lượt này]
    C -->|Có| E[Quét sự cố Ack sắp hết hạn]
    E --> F[Quét sự cố Ack đã quá hạn]
    F --> G[Quét sự cố Resolve sắp hết hạn]
    G --> H[Quét sự cố Resolve đã quá hạn]
    H --> I{Đã gửi cảnh báo loại này chưa?}
    I -->|Đã gửi| J[Bỏ qua]
    I -->|Chưa gửi| K[Gửi email cảnh báo]
    K --> L{Loại BREACHED?}
    L -->|Có| M[Leo thang: Gửi thêm cho Manager]
    L -->|Không| N[Gửi cho Analyst + Helpdesk]
    M --> O[Lưu vào sla_alert_history]
    N --> O
    O --> P([Hoàn tất lượt quét])
```

## V. Sơ đồ lớp

```mermaid
classDiagram
    class User {
        -Long id
        -String username
        -String password
        -String email
        -String fullName
        -String department
        -boolean enabled
        -int failedLoginAttempts
        -LocalDateTime accountLockedUntil
        -long tokenVersion
        +Set~Role~ roles
    }

    class Role {
        -Long id
        -RoleName name
        -String description
    }

    class Incident {
        -Long id
        -String incidentCode
        -String title
        -String description
        -String affectedSystem
        -IncidentSeverity severity
        -IncidentStatus status
        -LocalDateTime ackDueAt
        -LocalDateTime acknowledgedAt
        -LocalDateTime resolveDueAt
        -LocalDateTime resolvedAt
        -LocalDateTime closedAt
        -ResolutionType resolutionType
        +User reportedBy
        +User assignedTo
        +IncidentCategory category
        +List~IncidentLog~ logs
        +List~IoC~ iocs
        +List~IncidentTask~ tasks
        +List~IncidentAttachment~ attachments
    }

    class IncidentCategory {
        -Long id
        -String name
        -String description
        -IncidentSeverity defaultSeverity
    }

    class IncidentLog {
        -Long id
        -String actionType
        -String oldValue
        -String newValue
        -String note
        -String recordHash
        -LocalDateTime createdAt
        +Incident incident
        +User performedBy
    }

    class IoC {
        -Long id
        -IoCType type
        -String value
        -String description
        -String status
        -LocalDateTime removedAt
        +Incident incident
        +User removedBy
    }

    class IncidentTask {
        -Long id
        -String taskName
        -boolean isCompleted
        -LocalDateTime completedAt
        +Incident incident
        +User completedBy
    }

    class IncidentAttachment {
        -Long id
        -String fileName
        -String storagePath
        -String contentType
        -Long fileSize
        +Incident incident
        +User uploadedBy
    }

    class SlaAlertHistory {
        -Long id
        -SlaAlertType alertType
        -String recipientScope
        -LocalDateTime createdAt
        +Incident incident
    }

    User "1" -- "*" Role : has
    User "1" -- "*" Incident : reports
    User "1" -- "*" Incident : assigned to
    Incident "1" -- "*" IncidentLog : has
    Incident "1" -- "*" IoC : contains
    Incident "1" -- "*" IncidentTask : has
    Incident "1" -- "*" IncidentAttachment : has
    Incident "1" -- "*" SlaAlertHistory : triggers
    Incident "*" -- "1" IncidentCategory : belongs to
    IncidentLog "*" -- "1" User : performed by
    IoC "*" -- "0..1" User : removed by
    IncidentTask "*" -- "0..1" User : completed by
```

## VI. Thiết kế cơ sở dữ liệu

### 1. Mô hình ERD

*(Hình 3.8 — Sơ đồ ERD)*

```mermaid
erDiagram
    users ||--o{ user_roles : "has"
    roles ||--o{ user_roles : "has"
    users ||--o{ incidents : "reports (reported_by)"
    users ||--o{ incidents : "handles (assigned_to)"
    incident_categories ||--o{ incidents : "categorizes"
    incidents ||--o{ incident_logs : "has"
    incidents ||--o{ incident_attachments : "has"
    incidents ||--o{ incident_iocs : "contains"
    incidents ||--o{ incident_tasks : "has"
    incidents ||--o{ sla_alert_history : "triggers"
    users ||--o{ incident_logs : "performs"
    users ||--o{ incident_iocs : "removes (removed_by)"
    users ||--o{ incident_tasks : "completes (completed_by)"
    users ||--o{ refresh_tokens : "owns"
```

### 2. Cấu trúc các bảng

#### Bảng `users` — Người dùng

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | BIGINT | PK, Auto-increment | Khóa chính |
| username | VARCHAR(100) | NOT NULL, UNIQUE | Tên đăng nhập |
| password | VARCHAR(255) | NOT NULL | Mật khẩu đã hash (BCrypt) |
| email | VARCHAR(150) | NOT NULL, UNIQUE | Email |
| full_name | VARCHAR(150) | | Họ tên đầy đủ |
| department | VARCHAR(100) | | Phòng ban |
| enabled | BOOLEAN | NOT NULL, DEFAULT true | Trạng thái tài khoản |
| failed_login_attempts | INT | NOT NULL, DEFAULT 0 | Số lần đăng nhập sai liên tiếp |
| account_locked_until | TIMESTAMP | | Thời điểm hết khóa tài khoản |
| token_version | BIGINT | NOT NULL, DEFAULT 0 | Version thu hồi token |
| password_changed_at | TIMESTAMP | | Lần đổi mật khẩu gần nhất |
| created_at | TIMESTAMP | NOT NULL, DEFAULT now() | Ngày tạo |
| updated_at | TIMESTAMP | | Ngày cập nhật |

#### Bảng `roles` — Vai trò

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | BIGINT | PK, Auto-increment | Khóa chính |
| name | VARCHAR(30) | NOT NULL, UNIQUE | ADMIN / MANAGER / HELPDESK / ANALYST / REPORTER |
| description | VARCHAR(255) | | Mô tả vai trò |

#### Bảng `user_roles` — Liên kết User-Role (N:N)

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| user_id | BIGINT | PK, FK → users.id (CASCADE) | Người dùng |
| role_id | BIGINT | PK, FK → roles.id (CASCADE) | Vai trò |

#### Bảng `incident_categories` — Loại sự cố

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | BIGINT | PK, Auto-increment | Khóa chính |
| name | VARCHAR(100) | NOT NULL, UNIQUE | Tên loại: Mã độc, Phishing, Rò rỉ dữ liệu, ... |
| description | VARCHAR(500) | | Mô tả |
| default_severity | VARCHAR(20) | | Mức độ mặc định gợi ý khi chọn loại này |

#### Bảng `incidents` — Sự cố ATTT (Bảng trung tâm)

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | BIGINT | PK, Auto-increment | Khóa chính |
| incident_code | VARCHAR(30) | NOT NULL, UNIQUE | Mã hiển thị: INC-2026-000001 |
| title | VARCHAR(255) | NOT NULL | Tiêu đề sự cố |
| description | TEXT | | Mô tả chi tiết (mã hóa AES-GCM khi lưu DB) |
| affected_system | VARCHAR(255) | | Hệ thống bị ảnh hưởng |
| category_id | BIGINT | FK → incident_categories.id | Loại sự cố |
| severity | ENUM | NOT NULL | LOW / MEDIUM / HIGH / CRITICAL |
| status | ENUM | NOT NULL, DEFAULT 'NEW' | 8 trạng thái vòng đời |
| reported_by | BIGINT | FK → users.id | Người báo cáo |
| assigned_to | BIGINT | FK → users.id | Người được gán xử lý |
| detected_at | TIMESTAMP | | Thời điểm phát hiện sự cố |
| ack_due_at | TIMESTAMP | | Deadline tiếp nhận (SLA Ack) |
| acknowledged_at | TIMESTAMP | | Thời điểm thực tế tiếp nhận |
| resolve_due_at | TIMESTAMP | | Deadline giải quyết (SLA Resolve) |
| resolved_at | TIMESTAMP | | Thời điểm giải quyết thực tế |
| closed_at | TIMESTAMP | | Thời điểm đóng sự cố |
| resolution_type | ENUM | | TRUE_POSITIVE / FALSE_POSITIVE / BENIGN / NOT_APPLICABLE |
| sla_warning_sent | BOOLEAN | NOT NULL, DEFAULT false | Đã gửi SLA warning chưa |
| created_at | TIMESTAMP | NOT NULL, DEFAULT now() | Ngày tạo |
| updated_at | TIMESTAMP | | Ngày cập nhật |

#### Bảng `incident_logs` — Nhật ký kiểm toán

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | BIGINT | PK, Auto-increment | Khóa chính |
| incident_id | BIGINT | NOT NULL, FK → incidents.id (CASCADE) | Sự cố |
| performed_by | BIGINT | NOT NULL, FK → users.id | Người thực hiện |
| action_type | VARCHAR(50) | NOT NULL | CREATE / STATUS_CHANGE / ASSIGNMENT / COMMENT / ADD_IOC / ... |
| old_value | VARCHAR(255) | | Giá trị cũ |
| new_value | VARCHAR(255) | | Giá trị mới |
| note | TEXT | | Ghi chú |
| record_hash | VARCHAR(128) | | Hash SHA-256 dùng để kiểm tra tính nhất quán |
| created_at | TIMESTAMP | NOT NULL, DEFAULT now() | Thời điểm |

#### Bảng `incident_iocs` — Chỉ số thỏa hiệp (IoC)

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | BIGINT | PK, Auto-increment | Khóa chính |
| incident_id | BIGINT | NOT NULL, FK → incidents.id (CASCADE) | Sự cố |
| type | ENUM | NOT NULL | IPV4 / DOMAIN / URL / MD5_HASH / SHA256_HASH / EMAIL_ADDRESS / FILE_PATH |
| value | VARCHAR(255) | NOT NULL | Giá trị cụ thể |
| description | TEXT | | Mô tả |
| status | ENUM | NOT NULL, DEFAULT 'ACTIVE' | ACTIVE / REMOVED (soft delete) |
| removed_at | TIMESTAMP | | Thời điểm xóa mềm |
| removed_by | BIGINT | FK → users.id | Người xóa (truy vết trách nhiệm) |
| created_at | TIMESTAMP | NOT NULL, DEFAULT now() | Ngày tạo |

#### Bảng `incident_tasks` — Nhiệm vụ ứng phó (Playbook)

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | BIGINT | PK, Auto-increment | Khóa chính |
| incident_id | BIGINT | NOT NULL, FK → incidents.id (CASCADE) | Sự cố |
| task_name | VARCHAR(255) | NOT NULL | Tên nhiệm vụ |
| is_completed | BOOLEAN | NOT NULL, DEFAULT false | Đã hoàn thành? |
| completed_at | TIMESTAMP | | Thời điểm hoàn thành |
| completed_by | BIGINT | FK → users.id (SET NULL) | Người hoàn thành |

#### Bảng `incident_attachments` — Tệp đính kèm

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | BIGINT | PK, Auto-increment | Khóa chính |
| incident_id | BIGINT | NOT NULL, FK → incidents.id (CASCADE) | Sự cố |
| file_name | VARCHAR(255) | NOT NULL | Tên file gốc |
| storage_path | VARCHAR(500) | NOT NULL | Đường dẫn lưu trữ trên server |
| content_type | VARCHAR(100) | | MIME type |
| file_size | BIGINT | | Kích thước (bytes) |
| uploaded_by | BIGINT | FK → users.id | Người upload |
| uploaded_at | TIMESTAMP | NOT NULL, DEFAULT now() | Thời điểm upload |

#### Bảng `sla_alert_history` — Lịch sử cảnh báo SLA

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | BIGINT | PK, Auto-increment | Khóa chính |
| incident_id | BIGINT | NOT NULL, FK → incidents.id (CASCADE) | Sự cố |
| alert_type | ENUM | NOT NULL | ACK_WARNING / ACK_BREACHED / RESOLVE_WARNING / RESOLVE_BREACHED |
| recipient_scope | VARCHAR(30) | NOT NULL | OPERATIONAL (nhắc nhở) / ESCALATED (leo thang Manager) |
| created_at | TIMESTAMP | NOT NULL, DEFAULT now() | Thời điểm gửi |

> **Ràng buộc quan trọng:** `UNIQUE(incident_id, alert_type, recipient_key)` — mỗi cảnh báo chỉ gửi thành công một lần cho từng người nhận (chống spam nhưng vẫn hỗ trợ retry cục bộ).

#### Bảng `refresh_tokens` — Token làm mới phiên đăng nhập

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | BIGINT | PK, Auto-increment | Khóa chính |
| user_id | BIGINT | FK → users.id (CASCADE) | Người dùng |
| token | VARCHAR(255) | NOT NULL, UNIQUE | Giá trị token |
| expiry_date | TIMESTAMP | NOT NULL | Thời điểm hết hạn |

#### Bảng `security_audit_logs` — Nhật ký an ninh hệ thống

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | BIGINT | PK, Auto-increment | Khóa chính |
| username | VARCHAR(100) | | Tài khoản |
| ip_address | VARCHAR(45) | | Địa chỉ IP |
| action | VARCHAR(100) | NOT NULL | LOGIN_SUCCESS / LOGIN_FAILED / PASSWORD_CHANGE / ... |
| details | TEXT | | Chi tiết |
| created_at | TIMESTAMP | NOT NULL, DEFAULT now() | Thời điểm |

## VII. Thiết kế giao diện

### 1. Màn hình Đăng nhập (LoginPage)

- Form nhập Username + Password
- Hiển thị lỗi chung (không tiết lộ tài khoản có tồn tại hay không)
- Giao diện Dark mode, thiết kế Glassmorphism

### 2. Màn hình Dashboard điều hành (DashboardPage)

- **Tổng sự cố đang mở** (card số lớn)
- **Biểu đồ tròn:** Phân bổ sự cố theo Severity (LOW/MEDIUM/HIGH/CRITICAL)
- **Biểu đồ cột:** Phân bổ sự cố theo Status
- **Biểu đồ đường:** Xu hướng sự cố theo thời gian (tuần/tháng/năm)
- **SLA Compliance Rate** (tỷ lệ % tuân thủ SLA)
- **Resolution Breakdown** (biểu đồ tròn: TRUE_POSITIVE vs FALSE_POSITIVE)
- **Thời gian xử lý trung bình** theo mức độ (MTTR)

### 3. Màn hình Danh sách sự cố (IncidentListPage)

- Bảng phân trang hiển thị tất cả sự cố (theo quyền)
- Bộ lọc: theo Status, Severity, Assignee
- Toggle lọc SLA Overdue (chỉ hiện sự cố quá hạn)
- Tag màu cho Severity và Status
- Click vào sự cố → chuyển sang trang Chi tiết

### 4. Màn hình Chi tiết sự cố (IncidentDetailPage)

- **Header:** Mã sự cố, tiêu đề, badge severity + status
- **Thông tin chung:** Người báo cáo, người xử lý, hệ thống ảnh hưởng, loại sự cố
- **SLA Timeline:** Hiển thị deadline Ack/Resolve, bôi đỏ nếu quá hạn
- **Tab IoC:** Danh sách chỉ số thỏa hiệp (thêm/xóa)
- **Tab Tasks:** Checklist playbook tasks (thêm/toggle hoàn thành)
- **Tab Attachments:** Danh sách tệp đính kèm (upload/download)
- **Tab Audit Log:** Timeline toàn bộ hành động (append-only)
- **Nút hành động:** Chuyển trạng thái, Phân công, Thêm comment

### 5. Màn hình Khai báo sự cố (IncidentCreatePage)

- Form nhập: Tiêu đề, Mô tả, Loại sự cố (dropdown), Mức độ (dropdown), Hệ thống ảnh hưởng, Thời điểm phát hiện
- Validate trước khi submit
- Sau submit → chuyển sang trang Chi tiết sự cố vừa tạo

### 6. Màn hình Quản lý người dùng (UserManagementPage) — Chỉ ADMIN

- Bảng danh sách người dùng (username, email, vai trò, trạng thái)
- Modal tạo tài khoản mới
- Modal chỉnh sửa thông tin / vai trò
- Nút Vô hiệu hóa / Kích hoạt / Mở khóa / Buộc đổi mật khẩu / Thu hồi phiên

## VIII. Thiết kế xử lý

### 1. Xử lý Đăng nhập (Login)

| Bước | Xử lý |
|---|---|
| 1 | Nhận username + password từ client |
| 2 | Kiểm tra IP có bị block không (> 10 lần sai) |
| 3 | Kiểm tra tài khoản có bị khóa không |
| 4 | AuthenticationManager xác thực credentials |
| 5 | Nếu sai → Tăng `failed_login_attempts`, ghi `SecurityAuditLog` |
| 6 | Nếu đúng → Reset counter, sinh Access Token (JWT 15 phút) + Refresh Token (cookie 7 ngày) |
| 7 | Trả về `AuthResponse` (token, username, roles) |

### 2. Xử lý Tạo sự cố (Create Incident)

| Bước | Xử lý |
|---|---|
| 1 | Validate dữ liệu đầu vào |
| 2 | Lấy thông tin Category → xác định severity mặc định |
| 3 | Tính SLA: `ackDueAt`, `resolveDueAt` theo severity |
| 4 | Sinh `incidentCode` = `INC-{year}-{sequence 6 chữ số}` |
| 5 | Lưu sự cố vào DB (status = NEW) |
| 6 | Giữ phân loại ở dạng ước lượng đến khi Helpdesk hoặc cấp quản lý xác nhận |
| 7 | Ghi Audit Log (action = CREATE) |
| 8 | **After commit:** Gửi email + WebSocket notification |

### 3. Xử lý Chuyển trạng thái (Change Status)

| Bước | Xử lý |
|---|---|
| 1 | HELPDESK tiếp nhận, ANALYST xử lý ca được giao, ADMIN/MANAGER duyệt, đóng hoặc mở lại |
| 2 | Validate transition hợp lệ (`IncidentStatusTransitionValidator`) |
| 3 | Kiểm tra đã phân loại, đã phân công và đã hoàn thành checklist ở các bước tương ứng |
| 4 | Kiểm tra các trường bắt buộc khi trình duyệt, đóng, trả về hoặc mở lại |
| 5 | Cập nhật timestamp tương ứng (`acknowledgedAt`, `resolvedAt`, `closedAt`) |
| 6 | Khi mở lại, lưu lượt trước vào `incident_cycles`, tạo hạn xử lý và đặt lại checklist cho lượt mới |
| 7 | Ghi Audit Log (action = STATUS_CHANGE) |
| 8 | **After commit:** WebSocket notification |

### 4. Xử lý Phân công (Assign Incident)

| Bước | Xử lý |
|---|---|
| 1 | Kiểm tra quyền phân công |
| 2 | Validate: assignee phải có role ANALYST và đang enabled |
| 3 | Cập nhật `assigned_to` |
| 4 | Ghi Audit Log (action = ASSIGNMENT) |
| 5 | **After commit:** WebSocket thông báo cho assignee |

### 5. Xử lý Thêm/Xóa IoC

| Bước | Xử lý |
|---|---|
| **Thêm** | Validate type + value → INSERT → Ghi audit log (ADD_IOC) |
| **Xóa** | KHÔNG DELETE — Chuyển status = REMOVED, ghi `removed_by` + `removed_at` → Audit log (REMOVE_IOC) |

### 6. Xử lý Giám sát SLA tự động (SlaMonitorJob)

| Bước | Xử lý |
|---|---|
| 1 | Acquire scheduler lock (chống chạy song song trên nhiều instance) |
| 2 | Quét 4 loại: ACK_WARNING, ACK_BREACHED, RESOLVE_WARNING, RESOLVE_BREACHED |
| 3 | Với mỗi sự cố phát hiện → Kiểm tra `sla_alert_history` xem đã gửi chưa |
| 4 | Nếu chưa → Gửi email (BREACHED thì gửi thêm cho Manager) |
| 5 | Lưu vào `sla_alert_history` (UNIQUE constraint chống spam) |

### 7. Xử lý Xuất báo cáo Excel/PDF

| Bước | Xử lý |
|---|---|
| **Excel** | Lấy toàn bộ incidents → Apache POI tạo XSSFWorkbook → Header + Data rows → trả byte[] |
| **PDF** | Lấy toàn bộ incidents → OpenPDF tạo Document A4 landscape → PdfPTable 7 cột → trả byte[] |

### 8. Xử lý Tính Risk Score

| Yếu tố | Điểm |
|---|---|
| Severity LOW | +10 |
| Severity MEDIUM | +25 |
| Severity HIGH | +50 |
| Severity CRITICAL | +75 |
| Mỗi IoC đang ACTIVE (tối đa 3) | +5/IoC (max +15) |
| Hệ thống ảnh hưởng chứa "core/database/payment/production" | +15 |
| Quá hạn Ack SLA | +10 |
| Quá hạn Resolve SLA | +20 |
| **Tổng tối đa** | **100** |

Risk Level: 0-24 = LOW, 25-49 = MEDIUM, 50-74 = HIGH, 75-100 = CRITICAL

---

# CHƯƠNG IV. PHÁT TRIỂN / THỰC THI

## I. Màn hình Đăng nhập

Màn hình cho phép người dùng đăng nhập bằng tên tài khoản và mật khẩu. Các lỗi xác thực sử dụng cùng một thông báo để hạn chế việc suy đoán tài khoản có tồn tại hay không.

*(Hình 4.1 — Màn hình Đăng nhập)*

## II. Màn hình Dashboard điều hành

Dashboard cung cấp cái nhìn tổng quan cho đội SOC với các chỉ số quan trọng: tổng sự cố đang mở, phân bổ theo mức độ và trạng thái, tỷ lệ tuân thủ SLA (SLA Compliance Rate), phân tích chất lượng cảnh báo (Resolution Breakdown), thời gian xử lý trung bình theo mức độ, xu hướng sự cố theo thời gian. Dữ liệu cập nhật real-time qua WebSocket. Hỗ trợ lọc theo khung thời gian: Tuần / Tháng / Năm.

*(Hình 4.2 — Màn hình Dashboard điều hành)*

## III. Màn hình Danh sách sự cố

Hiển thị bảng phân trang danh sách toàn bộ sự cố (theo quyền truy cập của vai trò). Hỗ trợ lọc nhanh theo Trạng thái, Mức độ, Người xử lý và toggle "Chỉ hiện quá hạn SLA". Mỗi sự cố hiển thị mã, tiêu đề, severity tag (màu), status tag, người xử lý, thời gian tạo. Click vào sự cố để xem chi tiết.

*(Hình 4.3 — Màn hình Danh sách sự cố)*

## IV. Màn hình Chi tiết sự cố

Màn hình quan trọng nhất, hiển thị toàn bộ thông tin và cho phép thao tác xử lý sự cố:

- **Header:** Mã sự cố, tiêu đề, badge severity + status, nút hành động (chuyển trạng thái, phân công)
- **Thông tin chung:** Người báo cáo, người xử lý, hệ thống ảnh hưởng, loại sự cố, Risk Score
- **SLA Timeline:** Hiển thị deadline Ack/Resolve với progress bar, bôi đỏ nếu quá hạn
- **Tab IoC:** Bảng chỉ số thỏa hiệp (loại, giá trị, mô tả) — thêm mới / xóa mềm
- **Tab Tasks:** Checklist playbook với checkbox toggle — thêm mới / đánh dấu hoàn thành
- **Tab Attachments:** Upload/download tệp chứng cứ
- **Tab Audit Log:** Timeline toàn bộ hành động từ lúc tạo đến hiện tại

*(Hình 4.4 — Màn hình Chi tiết sự cố)*

## V. Màn hình Khai báo sự cố

Form cho Reporter (hoặc bất kỳ ai có quyền) khai báo sự cố mới. Các trường bao gồm: Tiêu đề (bắt buộc), Mô tả chi tiết, Loại sự cố (dropdown từ IncidentCategory), Mức độ nghiêm trọng (nếu không chọn sẽ lấy default từ Category), Hệ thống bị ảnh hưởng, Thời điểm phát hiện. Sau submit thành công, hệ thống tự động chuyển sang trang chi tiết sự cố vừa tạo.

*(Hình 4.5 — Màn hình Khai báo sự cố)*

## VI. Màn hình Quản lý người dùng

Chỉ dành cho vai trò ADMIN. Hiển thị bảng danh sách toàn bộ người dùng với thông tin: username, email, họ tên, phòng ban, vai trò (tag), trạng thái (Active/Disabled/Locked). Các chức năng: Tạo mới, Sửa thông tin, Vô hiệu hóa/Kích hoạt, Mở khóa tài khoản, Buộc đổi mật khẩu, Thu hồi phiên đăng nhập.

*(Hình 4.6 — Màn hình Quản lý người dùng)*

---

# CHƯƠNG V. TRIỂN KHAI

## I. Cài đặt

### Yêu cầu hệ thống

| Thành phần | Yêu cầu |
|---|---|
| JDK | 17 (bắt buộc) |
| Maven | 3.8+ |
| Node.js | 20.19+ hoặc 22.12+ |
| PostgreSQL | 15+ |
| Docker + Docker Compose | (Tùy chọn — khuyến nghị) |

### Hướng dẫn triển khai

**Bước 1:** Sao chép `.env.example` thành `.env`, điền các giá trị bí mật:

```bash
cp .env.example .env
# Sửa: POSTGRES_PASSWORD, JWT_SECRET, APP_ENCRYPTION_KEY, APP_BOOTSTRAP_ADMIN_PASSWORD
```

**Bước 2:** Khởi động hệ thống:

```bash
# Chạy bằng Docker (Khuyến nghị)
docker compose up -d postgres backend

# Hoặc chạy backend trực tiếp
mvn spring-boot:run
```

**Bước 3:** Khởi động Frontend:

```bash
cd incident-frontend
npm ci
npm run dev
# → http://localhost:5173
```

**Bước 4 (Tùy chọn):** Sinh dữ liệu demo:

```bash
SEED_USERNAME=admin SEED_PASSWORD='<mật-khẩu>' node seed.mjs
```

### Danh sách tình trạng cài đặt các chức năng

| STT | Chức năng | Trạng thái triển khai | Căn cứ kiểm tra |
|---|---|---|---|
| 1 | Đăng nhập / Đăng xuất / Refresh Token | Đã triển khai | Integration test xác thực và phân quyền |
| 2 | Giới hạn đăng nhập sai | Đã triển khai | Unit test và integration test xác thực |
| 3 | Quản lý người dùng và RBAC | Đã triển khai | Integration test API quản trị người dùng |
| 4 | Khai báo sự cố | Đã triển khai | Integration test tạo sự cố và validation |
| 5 | Luồng trạng thái 8 bước | Đã triển khai | Unit test transition và integration test luồng nghiệp vụ |
| 6 | Phân công sự cố | Đã triển khai | Integration test phân quyền theo vai trò |
| 7 | Quản lý IoC và soft delete | Đã triển khai | Unit test validation và integration test tương quan IoC |
| 8 | Playbook Tasks | Đã triển khai | Unit test service; chưa có E2E giao diện |
| 9 | Audit Log và hash chain | Đã triển khai | Unit test tạo và kiểm tra chuỗi băm |
| 10 | Giám sát SLA tự động | Đã triển khai | Unit test scheduler và lịch sử người nhận |
| 11 | Dashboard thống kê | Đã triển khai | Unit test service; chưa có E2E biểu đồ |
| 12 | Xuất Excel / PDF | Đã triển khai | Unit test nội dung và font PDF |
| 13 | Thông báo email | Có cấu hình | Mặc định tắt; cần SMTP để kiểm thử tích hợp thực tế |
| 14 | Cập nhật qua WebSocket | Đã triển khai | Unit test tín hiệu; chưa có E2E trình duyệt |
| 15 | Mã hóa trường mô tả | Đã triển khai | Unit test AES-GCM converter |
| 16 | Tệp đính kèm | Đã triển khai | Kiểm tra MIME, chữ ký tệp, kích thước và đường dẫn |
| 17 | Risk Score | Đã triển khai | Tính động từ severity, IoC, hệ thống ảnh hưởng và SLA |
| 18 | Giao diện sáng/tối | Đã triển khai | Kiểm tra thủ công |

## II. Thử nghiệm

### Kết quả kiểm thử tự động

| Hạng mục | Kết quả |
|---|---|
| Backend (JUnit, Spring Boot, Testcontainers/PostgreSQL) | 111/111 test thành công |
| Frontend (Vitest) | 9/9 test thành công trong 2 test suite |
| Frontend Oxlint | Không có lỗi |
| Frontend production build | Thành công |
| npm audit (production dependencies) | Không có lỗ hổng |
| Docker Compose validation | Hợp lệ |
| Docker image backend | Dockerfile có healthcheck; cần chạy lại build khi đóng gói bản nộp cuối |
| JaCoCo backend | 62,78% line coverage và 46,54% branch coverage; CI yêu cầu tối thiểu 40% line |

Pipeline CI tự động chạy các bước trên khi push hoặc tạo pull request và lưu báo cáo JaCoCo làm artifact.

### Tài khoản dùng để test các chức năng của ADMIN:
- **Tài khoản:** `admin`
- **Mật khẩu:** *(Mật khẩu đặt trong biến APP_BOOTSTRAP_ADMIN_PASSWORD khi khởi tạo)*

### Tài khoản dùng để test các chức năng của các vai trò khác:
> Sau khi đăng nhập bằng tài khoản Admin, sử dụng chức năng Quản lý người dùng để tạo tài khoản với các vai trò: MANAGER, HELPDESK, ANALYST, REPORTER.

### Kịch bản test đề xuất:

1. **Reporter** đăng nhập → Khai báo sự cố Ransomware (CRITICAL)
2. **Helpdesk** đăng nhập → Tiếp nhận (NEW→TRIAGE) → Phân công cho Analyst
3. **Analyst** đăng nhập → Điều tra → Thu thập IoC, hoàn thành checklist bắt buộc → Ghi tóm tắt và trình duyệt
4. **Manager** đăng nhập → Xem hàng chờ duyệt → Ghi kết luận, tác động, RCA và hậu kiểm nếu cần → Đóng hồ sơ → Xuất báo cáo
5. **Manager** có thể mở lại kèm lý do. Hồ sơ chuyển sang lượt xử lý mới và vẫn giữ dữ liệu báo cáo của lượt đã đóng.

---

# CHƯƠNG VI. KẾT LUẬN

## I. Kết quả đã thực hiện

Nhóm đã xây dựng được một hệ thống quản lý sự cố ATTT đáp ứng phạm vi chức năng đã xác định cho đồ án:

Phiên bản hiện tại tách thông tin khai báo khỏi hồ sơ kỹ thuật, bảo toàn tệp chứng cứ theo mã băm và hỗ trợ khóa tài khoản khẩn cấp đi kèm hàng bàn giao. Ca nghiêm trọng có thể leo thang trong lúc điều tra và yêu cầu xác nhận. Chủ dịch vụ xác nhận khôi phục. Phê duyệt ca thật mức cao yêu cầu người duyệt độc lập và tạo nhiệm vụ hậu kiểm. Dashboard tách ca tồn hiện tại khỏi số liệu theo kỳ.

1. **Quản lý vòng đời sự cố** bằng 8 trạng thái và các quy tắc chuyển đổi có kiểm soát
2. **Phân quyền RBAC 5 vai trò** (Admin, Manager, Helpdesk, Analyst, Reporter)
3. **Theo dõi SLA**: Tính thời hạn, quét định kỳ 15 phút và gửi email khi cấu hình SMTP được bật
4. **Quản lý IoC**: Hỗ trợ 7 loại chỉ số thỏa hiệp với cơ chế soft delete
5. **Playbook Tasks**: Tạo danh sách nhiệm vụ mẫu theo loại sự cố
6. **Kiểm tra toàn vẹn Audit Trail**: chuỗi băm SHA-256 giúp phát hiện nội dung nhật ký bị thay đổi
7. **Dashboard thống kê** với các chỉ số SLA, thời gian xử lý và kết luận sự cố
8. **Xuất báo cáo** Excel và PDF
9. **Bảo vệ truy cập và dữ liệu**: JWT, refresh token rotation, AES-GCM và giới hạn đăng nhập sai

## II. Ưu khuyết điểm

### Ưu điểm
- Luồng xử lý có phân vai và được xây dựng có tham khảo tài liệu của NIST, SANS
- Phân quyền được kiểm tra ở cả lớp bảo mật và lớp nghiệp vụ
- Cơ chế kiểm tra toàn vẹn nhật ký bằng hash chain
- Giao diện hỗ trợ chế độ sáng/tối
- Hỗ trợ cập nhật real-time qua WebSocket
- Báo cáo PDF nhúng font Unicode để hiển thị tiếng Việt có dấu
- Có cấu hình Docker Compose cho backend, PostgreSQL và pgAdmin

### Khuyết điểm
- Chưa tích hợp trực tiếp với hệ thống SIEM/IDS thực tế (Splunk, Wazuh)
- Chưa hỗ trợ đa ngôn ngữ (i18n)
- Chưa có tính năng tùy chỉnh SLA linh hoạt qua giao diện (đang hardcode trong code)
- Chưa có bộ kiểm thử E2E cho các luồng giao diện chính
- Chưa có image hoặc reverse proxy dành riêng cho frontend production

## III. Hướng mở rộng trong tương lai

1. Bổ sung kiểm thử E2E cho các luồng đăng nhập, khai báo, phân công, xử lý và đóng sự cố
2. Chuyển SLA và playbook mẫu sang bảng cấu hình có lịch sử thay đổi
3. Hoàn thiện quy trình đóng gói frontend và reverse proxy cho môi trường triển khai
4. Bổ sung cơ chế lưu trữ tệp ngoài local filesystem và chính sách sao lưu
5. Xây dựng API tiếp nhận cảnh báo có xác thực để tích hợp với SIEM/IDS trong giai đoạn sau
6. Tích hợp nguồn threat intelligence sau khi xác định yêu cầu bản quyền, hạn mức và chính sách bảo vệ dữ liệu

---

# TÀI LIỆU THAM KHẢO

1. NIST SP 800-61 Rev. 3 — *Incident Response Recommendations and Considerations for Cybersecurity Risk Management: A CSF 2.0 Community Profile*. National Institute of Standards and Technology, 2025. https://doi.org/10.6028/NIST.SP.800-61r3
2. NIST SP 800-61 Rev. 2 — *Computer Security Incident Handling Guide*. National Institute of Standards and Technology, 2012. Tài liệu đã được Rev. 3 thay thế; báo cáo sử dụng để giải thích mô hình bốn giai đoạn dùng khi thiết kế luồng trạng thái.
3. SANS Institute — *Incident Handler's Handbook*. SANS Institute, 2012.
4. Spring Boot Reference Documentation — https://docs.spring.io/spring-boot/
5. Spring Security Reference — https://docs.spring.io/spring-security/reference/
6. PostgreSQL 16 Documentation — https://www.postgresql.org/docs/16/
7. React Documentation — https://react.dev/
8. Ant Design — https://ant.design/
9. OWASP Cheat Sheet Series — https://cheatsheetseries.owasp.org/
10. JSON Web Token (JWT) — RFC 7519 — https://www.rfc-editor.org/rfc/rfc7519
11. Docker Documentation — https://docs.docker.com/
