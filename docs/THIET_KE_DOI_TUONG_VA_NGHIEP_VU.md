# BÁO CÁO THIẾT KẾ ĐỐI TƯỢNG VÀ ĐẶC TẢ NGHIỆP VỤ CHI TIẾT
## HỆ THỐNG QUẢN LÝ SỰ CỐ AN TOÀN THÔNG TIN THAM CHIẾU QUY TRÌNH SOC
**Học phần:** Phân tích và Thiết kế Hệ thống Thông tin (PTTK HTTT)<br>
**Đơn vị:** Học viện Công nghệ Bưu chính Viễn thông (PTIT)<br>
**Phiên bản tài liệu:** 1.0 — Đối chiếu với mã nguồn hiện tại

---

# MỤC LỤC
1. [TỔNG QUAN HỆ THỐNG VÀ CÁC TÁC NHÂN](#1-tổng-quan-hệ-thống-và-các-tác-nhân)
   - 1.1. Bối cảnh và Mục tiêu Hệ thống
   - 1.2. Danh mục Các Tác nhân Tham gia Hệ thống (Actors)
2. [THIẾT KẾ ĐỐI TƯỢNG DỮ LIỆU CHI TIẾT (ENTITY / OBJECT SPECIFICATION)](#2-thiết-kế-đối-tượng-dữ-liệu-chi-tiết)
   - 2.1. Đối tượng Người dùng & Vai trò (`User`, `Role`, `UserRole`)
   - 2.2. Đối tượng Sự cố ATTT (`Incident` - Thực thể trung tâm)
   - 2.3. Đối tượng Danh mục Phân loại Sự cố (`IncidentCategory`)
   - 2.4. Đối tượng Nhật ký Kiểm toán (`IncidentLog`)
   - 2.5. Đối tượng Chỉ số Thỏa hiệp (`IoC` - Indicator of Compromise)
   - 2.6. Đối tượng Nhiệm vụ Quy trình Ứng phó (`IncidentTask` / Playbook)
   - 2.7. Đối tượng Tệp Chứng cứ Đính kèm (`IncidentAttachment`)
   - 2.8. Đối tượng Lịch sử Cảnh báo SLA (`SlaAlertHistory`)
   - 2.9. Đối tượng Xác thực & An ninh (`RefreshToken`, `SecurityAuditLog`)
3. [MÔ HÌNH QUAN HỆ ĐỐI TƯỢNG (CLASS DIAGRAM & LOGICAL SCHEMA)](#3-mô-hình-quan-hệ-đối-tượng)
   - 3.1. Sơ đồ Lớp Thực thể (Mermaid Class Diagram)
   - 3.2. Bảng Ràng buộc Quan hệ & Tính Toàn vẹn Dữ liệu
4. [ĐẶC TẢ NGHIỆP VỤ CHI TIẾT (DETAILED BUSINESS PROCESSES)](#4-đặc-tả-nghiệp-vụ-chi-tiết)
   - 4.1. Nghiệp vụ Quản lý Định danh & Xác thực (IAM & Security)
   - 4.2. Nghiệp vụ Tiếp nhận & Khởi tạo Sự cố (Incident Ingestion & SLA Calculation)
   - 4.3. Nghiệp vụ Phân loại Sơ bộ & Điều phối Phân công (Triage & Assignment)
   - 4.4. Nghiệp vụ Điều tra, Thu thập Chứng cứ & Xử lý Kỹ thuật (Investigation & IoC Tracking)
   - 4.5. Nghiệp vụ Cô lập, Khắc phục & Đóng Sự cố (Containment, Resolution & Closure)
   - 4.6. Nghiệp vụ Tự động Giám sát SLA & Leo thang Cảnh báo (Automated SLA Escalation)
   - 4.7. Nghiệp vụ Kiểm toán Bất biến & Chống Giả mạo Dữ liệu (Tamper-evident Forensic Audit Trail)
   - 4.8. Nghiệp vụ Đo lường Hiệu năng SOC, Thống kê & Xuất Báo cáo
5. [MA TRẬN PHÂN QUYỀN TRUY CẬP (RBAC MATRIX)](#5-ma-trận-phân-quyền-truy-cập)
6. [BẢNG TẬP HỢP CÁC QUY TẮC NGHIỆP VỤ (BUSINESS RULES CATALOG)](#6-bảng-tập-hợp-các-quy-tắc-nghiệp-vụ)

---

# 1. TỔNG QUAN HỆ THỐNG VÀ CÁC TÁC NHÂN

## 1.1. Bối cảnh và Mục tiêu Hệ thống
Trong môi trường doanh nghiệp, việc xử lý sự cố ATTT cần một quy trình thống nhất để phân công trách nhiệm, theo dõi thời hạn và lưu vết quyết định. Luồng trạng thái của hệ thống tham khảo mô hình xử lý trong **NIST SP 800-61 Rev. 2** và tài liệu của SANS:
$$\text{Preparation} \longrightarrow \text{Identification} \longrightarrow \text{Containment} \longrightarrow \text{Eradication} \longrightarrow \text{Recovery} \longrightarrow \text{Lessons Learned}$$

NIST SP 800-61 Rev. 3 đã thay thế Rev. 2 từ tháng 04/2025 và đặt ứng phó sự cố trong bối cảnh Cybersecurity Framework 2.0. Rev. 2 vẫn được nêu tại đây để giải thích nguồn gốc của mô hình trạng thái đã triển khai; hệ thống không tuyên bố đạt chứng nhận hay tuân thủ đầy đủ một tiêu chuẩn NIST.

**Mục tiêu cốt lõi của hệ thống:**
1. **Quản lý vòng đời sự cố:** Chuyển đổi trạng thái theo các quy tắc đã định nghĩa: `NEW` $\rightarrow$ `TRIAGE` $\rightarrow$ `INVESTIGATING` $\rightarrow$ `CONTAINED` $\rightarrow$ `RECOVERED` $\rightarrow$ `RESOLVED` $\rightarrow$ `CLOSED` (và `REOPENED` khi cần).
2. **Theo dõi thời hạn xử lý (SLA Tracking):** Tự động tính thời hạn tiếp nhận và thời hạn giải quyết dựa trên mức độ nghiêm trọng (`CRITICAL`, `HIGH`, `MEDIUM`, `LOW`).
3. **Truy vết chứng cứ số (Digital Forensics):** Hỗ trợ lưu trữ, phân loại các chỉ số thỏa hiệp (**IoC** - Indicators of Compromise), tài liệu bằng chứng đính kèm và danh mục nhiệm vụ ứng phó (**Playbook Tasks**).
4. **Nhật ký có khả năng phát hiện sửa đổi (Tamper-evident Audit Trail):** Sử dụng chuỗi băm **SHA-256** liên kết tuần tự để kiểm tra tính nhất quán của lịch sử xử lý sự cố.
5. **Bảo vệ dữ liệu:** Mã hóa trường mô tả bằng **AES-GCM 256-bit**, giới hạn số lần đăng nhập sai và phân quyền dựa trên vai trò (**RBAC**).

---

## 1.2. Danh mục Các Tác nhân Tham gia Hệ thống (Actors)

| Tác nhân (Actor) | Vai trò hệ thống | Trách nhiệm và Quyền hạn chính |
| :--- | :--- | :--- |
| **Quản trị viên (ADMIN)** | `ROLE_ADMIN` | Toàn quyền quản trị người dùng, phân vai trò, mở/khóa tài khoản, cấu hình tham số hệ thống, giám sát nhật ký an ninh hệ thống (`SecurityAuditLog`). |
| **Quản lý SOC (MANAGER)** | `ROLE_MANAGER` | Giám sát toàn bộ sự cố, thẩm định chất lượng xử lý, phê duyệt đóng sự cố (`CLOSED`), phân loại bản chất sự cố (`ResolutionType`: True/False Positive), xem báo cáo điều hành và nhận cảnh báo leo thang SLA. |
| **Điều phối viên (HELPDESK)** | `ROLE_HELPDESK` | Trực bàn tiếp nhận sơ bộ (Tier-1 SOC), xác minh sự cố mới, thực hiện chuyển trạng thái sang `TRIAGE`, điều phối và phân công sự cố cho Chuyên viên (`ANALYST`) phù hợp. |
| **Chuyên viên SOC (ANALYST)** | `ROLE_ANALYST` | Chuyên viên kỹ thuật điều tra và xử lý (Tier-2/Tier-3 SOC). Tiếp nhận điều tra, cập nhật IoC, hoàn thành nhiệm vụ playbook, cô lập hệ thống, đưa hệ thống về trạng thái an toàn và chuyển trạng thái sự cố sang `RESOLVED`. |
| **Người báo cáo (REPORTER)** | `ROLE_REPORTER` | Cán bộ nhân viên toàn đơn vị. Khai báo các sự cố hoặc dấu hiệu bất thường về ATTT, theo dõi tiến độ và nhận phản hồi của các sự cố do chính mình báo cáo. |
| **Tác nhân Hệ thống (SYSTEM)** | `Scheduler / Internal` | Tiến trình ngầm tự động: Quét kiểm tra SLA định kỳ 15 phút/lần, gửi email cảnh báo tự động, phát tín hiệu thời gian thực qua WebSocket, tự động tính Risk Score và băm mã kiểm toán. |

---

# 2. THIẾT KẾ ĐỐI TƯỢNG DỮ LIỆU CHI TIẾT

## 2.1. Đối tượng Người dùng & Vai trò (`User`, `Role`, `UserRole`)

### A. Đối tượng `Role` (Vai trò)
- **Ý nghĩa nghiệp vụ:** Định nghĩa danh mục vai trò người dùng trong hệ thống RBAC, kiểm soát phân quyền truy cập endpoint và hành vi nghiệp vụ.
- **Thuộc tính:**
  | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Diễn giải |
  | :--- | :--- | :--- | :--- |
  | `id` | `Long` | PK, Auto Increment | Mã định danh vai trò |
  | `name` | `RoleName` (Enum) | NOT NULL, UNIQUE, varchar(30) | Tên vai trò: `ADMIN`, `MANAGER`, `HELPDESK`, `ANALYST`, `REPORTER` |
  | `description` | `String` | varchar(255) | Mô tả chi tiết vai trò và quyền hạn |

### B. Đối tượng `User` (Người dùng)
- **Ý nghĩa nghiệp vụ:** Lưu trữ thông tin tài khoản cán bộ nhân viên, thông tin an ninh tài khoản, trạng thái khóa và quản lý phiên.
- **Thuộc tính:**
  | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Diễn giải |
  | :--- | :--- | :--- | :--- |
  | `id` | `Long` | PK, Auto Increment | Mã định danh người dùng |
  | `username` | `String` | NOT NULL, UNIQUE, varchar(100) | Tên tài khoản đăng nhập |
  | `password` | `String` | NOT NULL, varchar(255) | Mật khẩu băm (BCrypt Hash) |
  | `email` | `String` | NOT NULL, UNIQUE, varchar(150) | Email nhận thông báo và cảnh báo SLA |
  | `fullName` | `String` | varchar(150) | Họ và tên đầy đủ |
  | `department` | `String` | varchar(100) | Phòng ban / Đơn vị công tác |
  | `enabled` | `boolean` | NOT NULL, Default: `true` | Trạng thái hoạt động tài khoản |
  | `failedLoginAttempts`| `int` | NOT NULL, Default: `0` | Số lần đăng nhập thất bại liên tiếp |
  | `accountLockedUntil` | `LocalDateTime` | Nullable | Thời điểm hết hạn khóa tạm thời do brute-force |
  | `tokenVersion` | `Long` | NOT NULL, Default: `0` | Phiên bản token dùng để thu hồi tức thì toàn bộ JWT cũ |
  | `passwordChangedAt` | `LocalDateTime` | Nullable | Thời điểm đổi mật khẩu gần nhất |
  | `createdAt` | `LocalDateTime` | NOT NULL, Default: `now()` | Thời điểm tạo tài khoản |
  | `updatedAt` | `LocalDateTime` | Nullable | Thời điểm cập nhật thông tin |
- **Quan hệ:**
  - $n - n$ với `Role` thông qua bảng liên kết `user_roles`.
  - $1 - n$ với `Incident` (vai trò `reportedBy` - người báo cáo).
  - $1 - n$ với `Incident` (vai trò `assignedTo` - chuyên viên xử lý).

---

## 2.2. Đối tượng Sự cố ATTT (`Incident` - Thực thể trung tâm)

- **Ý nghĩa nghiệp vụ:** Thực thể trọng tâm quản lý toàn bộ vòng đời của một sự cố an ninh mạng từ lúc tiếp nhận, phân tích, xử lý đến khi đóng sự cố.
- **Thuộc tính chi tiết:**
  | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Diễn giải |
  | :--- | :--- | :--- | :--- |
  | `id` | `Long` | PK, Auto Increment | Mã định danh nội bộ |
  | `incidentCode` | `String` | NOT NULL, UNIQUE, varchar(30) | Mã sự cố hiển thị chuẩn `INC-YYYY-XXXXXX` |
  | `title` | `String` | NOT NULL, varchar(255) | Tiêu đề tóm tắt sự cố |
  | `description` | `String` | TEXT (Mã hóa AES-GCM) | Mô tả chi tiết sự cố (được tự động mã hóa AES-GCM trong DB) |
  | `affectedSystem` | `String` | varchar(255) | Hệ thống/máy chủ bị ảnh hưởng (vd: Core Banking, Web Portal) |
  | `category` | `IncidentCategory` | FK $\rightarrow$ `incident_categories.id` | Loại sự cố ATTT |
  | `reportedSeverity` / `severity` | `IncidentSeverity` (Enum) | varchar(20) | Mức ước lượng của người báo cáo và mức dùng cho vận hành. Sau phân loại, `severity` là mức đã xác nhận. |
  | `triagedAt` | `LocalDateTime` | Nullable | Mốc xác nhận phân loại. Bắt buộc có trước khi điều tra. |
  | `duplicateOf` | `Incident` | FK tự tham chiếu, nullable | Hồ sơ gốc được tạo trước nếu khai báo trùng. |
  | `cycleNumber` / `cycleStartedAt` | `int` / `LocalDateTime` | NOT NULL | Số và mốc bắt đầu lượt xử lý hiện tại. Lượt hoàn tất cũ lưu trong `incident_cycles` khi mở lại. |
  | `status` | `IncidentStatus` (Enum) | NOT NULL, varchar(30) | Trạng thái vòng đời sự cố |
  | `reportedBy` | `User` | FK $\rightarrow$ `users.id` | Người phát hiện/khai báo sự cố |
  | `assignedTo` | `User` | FK $\rightarrow$ `users.id`, Nullable | Chuyên viên SOC được phân công xử lý |
  | `detectedAt` | `LocalDateTime` | Nullable | Thời điểm phát hiện sự cố trên thực tế |
  | `ackDueAt` | `LocalDateTime` | Nullable, Indexed | Hạn chót tiếp nhận sự cố theo SLA (MTTA Target) |
  | `acknowledgedAt` | `LocalDateTime` | Nullable | Thời điểm thực tế sự cố được tiếp nhận (`TRIAGE`/`INVESTIGATING`) |
  | `resolveDueAt` | `LocalDateTime` | Nullable, Indexed | Hạn chót giải quyết sự cố theo SLA (MTTR Target) |
  | `resolvedAt` | `LocalDateTime` | Nullable | Thời điểm chuyên viên hoàn thành khắc phục (`RESOLVED`) |
  | `closedAt` | `LocalDateTime` | Nullable | Thời điểm Manager/Admin phê duyệt đóng sự cố (`CLOSED`) |
  | `resolutionType` | `ResolutionType` (Enum) | Nullable, varchar(30) | Kết luận: `TRUE_POSITIVE`, `FALSE_POSITIVE`, `BENIGN`, `NOT_APPLICABLE`, `DUPLICATE`. |
  | `slaWarningSent` | `boolean` | NOT NULL, Default: `false` | Cờ ghi nhận đã gửi cảnh báo SLA sắp hạn hay chưa |
  | `version` | `long` | NOT NULL, Default: `0` | Trường hỗ trợ Optimistic Locking chống xung đột ghi đồng thời |
  | `createdAt` | `LocalDateTime` | NOT NULL, Default: `now()` | Thời điểm tạo sự cố trên hệ thống |
  | `updatedAt` | `LocalDateTime` | Nullable | Thời điểm cập nhật thông tin gần nhất |

- **Các trường tính toán động (Derived Fields / Non-persistent):**
  - `riskScore`: Điểm rủi ro tính theo thang 0 - 100 dựa trên Severity, số lượng IoC, tính chất hệ thống cốt lõi và tình trạng vi phạm SLA.
  - `riskLevel`: Xếp loại mức rủi ro động: `CRITICAL` ($\ge 75$), `HIGH` ($\ge 50$), `MEDIUM` ($\ge 25$), `LOW` ($< 25$).

---

## 2.3. Đối tượng Danh mục Phân loại Sự cố (`IncidentCategory`)

- **Ý nghĩa nghiệp vụ:** Phân loại sự cố an ninh mạng theo chuẩn chuẩn hóa (Phishing, Malware, Data Leak, DoS, Unauthorized Access,...). Giúp thiết lập mức nghiêm trọng mặc định và tự động gắn checklist ứng phó ban đầu (Playbook Tasks).
- **Thuộc tính:**
  | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Diễn giải |
  | :--- | :--- | :--- | :--- |
  | `id` | `Long` | PK, Auto Increment | Mã danh mục |
  | `name` | `String` | NOT NULL, UNIQUE, varchar(100) | Tên loại sự cố (vd: Tấn công giả mạo - Phishing) |
  | `description` | `String` | varchar(500) | Hướng dẫn nhận diện và phạm vi loại sự cố |
  | `defaultSeverity` | `IncidentSeverity` | varchar(20) | Mức độ nghiêm trọng gợi ý mặc định |

---

## 2.4. Đối tượng Nhật ký Kiểm toán (`IncidentLog`)

- **Ý nghĩa nghiệp vụ:** Lưu vết các thao tác nghiệp vụ trên sự cố như đổi trạng thái, phân công, bình luận, thêm/xóa IoC và cập nhật thông tin. Ứng dụng chỉ cung cấp thao tác thêm bản ghi, không cung cấp API sửa hoặc xóa nhật ký.
- **Cơ chế hash chain:** Mỗi bản ghi được liên kết với bản ghi liền trước thông qua `previousHash`; `recordHash` được tính bằng SHA-256. Cơ chế này hỗ trợ phát hiện nội dung hoặc thứ tự bản ghi không còn nhất quán, nhưng không thay thế chữ ký số hay kho lưu trữ bất biến ở tầng hạ tầng.
- **Thuộc tính:**
  | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Diễn giải |
  | :--- | :--- | :--- | :--- |
  | `id` | `Long` | PK, Auto Increment | Mã định danh bản ghi log |
  | `incident` | `Incident` | FK $\rightarrow$ `incidents.id`, Cascade Delete | Sự cố liên kết |
  | `performedBy` | `User` | FK $\rightarrow$ `users.id` | Người thực hiện thao tác |
  | `actionType` | `String` | NOT NULL, varchar(50) | Loại hành động: `CREATE`, `STATUS_CHANGE`, `ASSIGNMENT`, `COMMENT`, `UPDATE`, `ADD_IOC`, `REMOVE_IOC`, `ADD_TASK`, `UPDATE_TASK` |
  | `oldValue` | `String` | varchar(255) | Giá trị cũ trước khi sửa đổi |
  | `newValue` | `String` | varchar(255) | Giá trị mới sau khi sửa đổi |
  | `note` | `String` | TEXT | Nội dung ghi chú, giải trình kỹ thuật hoặc biên bản |
  | `previousHash` | `String` | varchar(128) | Giá trị băm SHA-256 của bản ghi log trước đó |
  | `recordHash` | `String` | varchar(128) | Giá trị băm SHA-256 của chính bản ghi hiện tại |
  | `createdAt` | `LocalDateTime` | NOT NULL, Default: `now()` | Thời điểm thực hiện hành động |

---

## 2.5. Đối tượng Chỉ số Thỏa hiệp (`IoC` - Indicator of Compromise)

- **Ý nghĩa nghiệp vụ:** Quản lý bằng chứng kỹ thuật và các dấu hiệu nhận biết xâm nhập số phục vụ điều tra số (Forensics) và cấu hình chặn lọc trên Firewall/SIEM/EDR.
- **Thuộc tính:**
  | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Diễn giải |
  | :--- | :--- | :--- | :--- |
  | `id` | `Long` | PK, Auto Increment | Mã chỉ số IoC |
  | `incident` | `Incident` | FK $\rightarrow$ `incidents.id` | Sự cố phát hiện IoC này |
  | `type` | `IoCType` (Enum) | NOT NULL, varchar(30) | Phân loại IoC: `IPV4`, `DOMAIN`, `URL`, `MD5_HASH`, `SHA256_HASH`, `EMAIL_ADDRESS`, `FILE_PATH` |
  | `value` | `String` | NOT NULL, varchar(255) | Giá trị kỹ thuật cụ thể (vd: `192.168.1.100`, `malware.exe`) |
  | `description` | `String` | TEXT | Ghi chú ngữ cảnh phát hiện (vd: C&C Server) |
  | `status` | `IoCStatus` (Enum) | NOT NULL, Default: `ACTIVE` | Trạng thái: `ACTIVE` (đang có hiệu lực), `REMOVED` (đã loại trừ) |
  | `createdAt` | `LocalDateTime` | NOT NULL, Default: `now()` | Thời điểm thêm IoC |
  | `removedAt` | `LocalDateTime` | Nullable | Thời điểm gỡ bỏ/loại trừ |
  | `removedBy` | `User` | FK $\rightarrow$ `users.id`, Nullable | Người thẩm định gỡ bỏ IoC |

---

## 2.6. Đối tượng Nhiệm vụ Quy trình Ứng phó (`IncidentTask` / Playbook)

- **Ý nghĩa nghiệp vụ:** Chia nhỏ quy trình xử lý sự cố thành các bước hành động cụ thể (SOP - Standard Operating Procedure) theo từng danh mục tấn công.
- **Thuộc tính:**
  | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Diễn giải |
  | :--- | :--- | :--- | :--- |
  | `id` | `Long` | PK, Auto Increment | Mã nhiệm vụ |
  | `incident` | `Incident` | FK $\rightarrow$ `incidents.id` | Sự cố chứa nhiệm vụ này |
  | `taskName` | `String` | NOT NULL, varchar(255) | Tên đầu việc (vd: "Cô lập máy chủ", "Reset mật khẩu") |
  | `isCompleted` | `boolean` | NOT NULL, Default: `false` | Trạng thái hoàn thành bước xử lý |
  | `completedAt` | `LocalDateTime` | Nullable | Thời điểm hoàn thành |
  | `completedBy` | `User` | FK $\rightarrow$ `users.id`, Nullable | Chuyên viên đã hoàn thành công việc |

---

## 2.7. Đối tượng Tệp Chứng cứ Đính kèm (`IncidentAttachment`)

- **Ý nghĩa nghiệp vụ:** Lưu tệp hỗ trợ quá trình xử lý sự cố. Phiên bản hiện tại chấp nhận ảnh JPEG/PNG, PDF và tệp văn bản; nội dung được kiểm tra kích thước, MIME và chữ ký tệp trước khi lưu.
- **Thuộc tính:**
  | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Diễn giải |
  | :--- | :--- | :--- | :--- |
  | `id` | `Long` | PK, Auto Increment | Mã tài liệu đính kèm |
  | `incident` | `Incident` | FK $\rightarrow$ `incidents.id` | Sự cố liên kết |
  | `fileName` | `String` | NOT NULL, varchar(255) | Tên tệp gốc do người dùng tải lên |
  | `storagePath` | `String` | NOT NULL, varchar(500) | Đường dẫn lưu trữ an toàn trên máy chủ lưu trữ |
  | `contentType` | `String` | varchar(100) | Định dạng MIME của tệp (vd: `image/png`, `application/pdf`) |
  | `fileSize` | `Long` | Bigint | Dung lượng tệp tính bằng byte |
  | `uploadedBy` | `User` | FK $\rightarrow$ `users.id` | Cán bộ tải tệp lên |
  | `uploadedAt` | `LocalDateTime` | NOT NULL, Default: `now()` | Thời điểm tải lên |

---

## 2.8. Đối tượng Lịch sử Cảnh báo SLA (`SlaAlertHistory`)

- **Ý nghĩa nghiệp vụ:** Ghi nhận lịch sử gửi email cảnh báo vi phạm thời gian SLA, bảo đảm tính duy nhất và chống gửi lặp cảnh báo (Idempotency).
- **Thuộc tính:**
  | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Diễn giải |
  | :--- | :--- | :--- | :--- |
  | `id` | `Long` | PK, Auto Increment | Mã bản ghi cảnh báo |
  | `incident` | `Incident` | FK $\rightarrow$ `incidents.id` | Sự cố bị cảnh báo |
  | `alertType` | `SlaAlertType` (Enum) | NOT NULL, varchar(30) | Loại vi phạm: `ACK_WARNING`, `ACK_BREACHED`, `RESOLVE_WARNING`, `RESOLVE_BREACHED` |
  | `recipientScope`| `String` | NOT NULL, varchar(30) | Phạm vi gửi: `OPERATIONAL` (Chuyên viên/Helpdesk), `ESCALATED` (Quản lý SOC) |
  | `recipientKey` | `String` | NOT NULL, varchar(200) | Định danh người nhận đã nhận email thành công, phục vụ retry cục bộ |
  | `createdAt` | `LocalDateTime` | NOT NULL, Default: `now()` | Thời điểm gửi cảnh báo |

> **Ràng buộc duy nhất (Unique Constraint):** Bộ `(incident_id, alert_type, recipient_key)` là UNIQUE để không gửi lặp cho người đã nhận, đồng thời vẫn retry được riêng người nhận gặp lỗi.

---

## 2.9. Đối tượng Xác thực & An ninh (`RefreshToken`, `SecurityAuditLog`)

### A. Đối tượng `RefreshToken`
- **Ý nghĩa nghiệp vụ:** Lưu giá trị băm của refresh token; token gốc được gửi bằng HttpOnly cookie. Cơ chế xoay vòng làm giảm khả năng tái sử dụng token cũ sau khi refresh thành công.
- **Thuộc tính:** `id` (PK), `user` (FK), `token` (Unique), `expiryDate` (Thời điểm hết hạn).

### B. Đối tượng `SecurityAuditLog`
- **Ý nghĩa nghiệp vụ:** Ghi nhận các sự kiện bảo mật toàn hệ thống: brute-force login thất bại, tài khoản bị khóa, truy cập trái quyền, đặt lại mật khẩu admin.
- **Thuộc tính:** `id` (PK), `username`, `ipAddress`, `action`, `details`, `createdAt`.

---

# 3. MÔ HÌNH QUAN HỆ ĐỐI TƯỢNG

## 3.1. Sơ đồ Lớp Thực thể (Mermaid Class Diagram)

```mermaid
classDiagram
    class User {
        +Long id
        +String username
        +String password
        +String email
        +String fullName
        +String department
        +boolean enabled
        +int failedLoginAttempts
        +LocalDateTime accountLockedUntil
        +Long tokenVersion
        +LocalDateTime passwordChangedAt
    }

    class Role {
        +Long id
        +RoleName name
        +String description
    }

    class Incident {
        +Long id
        +String incidentCode
        +String title
        +String description
        +String affectedSystem
        +IncidentSeverity severity
        +IncidentStatus status
        +LocalDateTime detectedAt
        +LocalDateTime ackDueAt
        +LocalDateTime acknowledgedAt
        +LocalDateTime resolveDueAt
        +LocalDateTime resolvedAt
        +LocalDateTime closedAt
        +ResolutionType resolutionType
        +int calculateRiskScore()
        +String getRiskLevel()
    }

    class IncidentCategory {
        +Long id
        +String name
        +String description
        +IncidentSeverity defaultSeverity
    }

    class IncidentLog {
        +Long id
        +String actionType
        +String oldValue
        +String newValue
        +String note
        +String previousHash
        +String recordHash
        +LocalDateTime createdAt
    }

    class IoC {
        +Long id
        +IoCType type
        +String value
        +String description
        +IoCStatus status
        +LocalDateTime createdAt
        +LocalDateTime removedAt
    }

    class IncidentTask {
        +Long id
        +String taskName
        +boolean isCompleted
        +LocalDateTime completedAt
    }

    class IncidentAttachment {
        +Long id
        +String fileName
        +String storagePath
        +String contentType
        +Long fileSize
        +LocalDateTime uploadedAt
    }

    class SlaAlertHistory {
        +Long id
        +SlaAlertType alertType
        +String recipientScope
        +LocalDateTime createdAt
    }

    User "n" <--> "m" Role : user_roles
    User "1" --> "0..*" Incident : reportedBy
    User "1" --> "0..*" Incident : assignedTo
    IncidentCategory "1" --> "0..*" Incident : categories
    Incident "1" *-- "0..*" IncidentLog : logs
    Incident "1" *-- "0..*" IoC : iocs
    Incident "1" *-- "0..*" IncidentTask : tasks
    Incident "1" *-- "0..*" IncidentAttachment : attachments
    Incident "1" *-- "0..*" SlaAlertHistory : sla_alerts
    User "1" --> "0..*" IncidentLog : performedBy
    User "1" --> "0..*" IoC : removedBy
    User "1" --> "0..*" IncidentTask : completedBy
    User "1" --> "0..*" IncidentAttachment : uploadedBy
```

## 3.2. Bảng Ràng buộc Quan hệ & Tính Toàn vẹn Dữ liệu

| Bảng nguồn | Bảng đích | Khóa ngoại | Bản số (Cardinality) | Hành vi khi Xóa bản ghi cha (On Delete) |
| :--- | :--- | :--- | :--- | :--- |
| `user_roles` | `users` | `user_id` | $n - 1$ | `CASCADE` |
| `user_roles` | `roles` | `role_id` | $n - 1$ | `CASCADE` |
| `incidents` | `incident_categories` | `category_id` | $n - 1$ | `RESTRICT / NO ACTION` (Không xóa danh mục nếu đang có sự cố) |
| `incidents` | `users` | `reported_by` | $n - 1$ | `RESTRICT` |
| `incidents` | `users` | `assigned_to` | $n - 1$ | `SET NULL` |
| `incident_logs` | `incidents` | `incident_id` | $n - 1$ | `CASCADE` |
| `incident_logs` | `users` | `performed_by` | $n - 1$ | `RESTRICT` |
| `incident_iocs` | `incidents` | `incident_id` | $n - 1$ | `CASCADE` |
| `incident_tasks` | `incidents` | `incident_id` | $n - 1$ | `CASCADE` |
| `incident_tasks` | `users` | `completed_by` | $n - 1$ | `SET NULL` |
| `incident_attachments`| `incidents` | `incident_id` | $n - 1$ | `CASCADE` |
| `sla_alert_history` | `incidents` | `incident_id` | $n - 1$ | `CASCADE` |

---

# 4. ĐẶC TẢ NGHIỆP VỤ CHI TIẾT

## 4.1. Nghiệp vụ Quản lý Định danh & Xác thực (IAM & Security)

### A. Quy trình Đăng nhập & Kiểm soát Tấn công Brute-force
1. **Tiếp nhận yêu cầu:** Người dùng gửi `username` và `password` qua API `POST /api/auth/login`.
2. **Kiểm tra trạng thái IP & Khóa tài khoản:**
   - Hệ thống kiểm tra trong bộ nhớ đệm `LoginAttemptService`: Nếu địa chỉ IP client đang bị chặn, hoặc tài khoản đang trong thời gian bị khóa (`accountLockedUntil > now()`), hệ thống trả về ngay lỗi `401 Unauthorized`.
   - **Bảo mật chống Enumeration Attack:** Mọi trường hợp thất bại (sai mật khẩu, tài khoản không tồn tại, tài khoản bị vô hiệu hóa, tài khoản bị khóa) đều trả về một thông báo lỗi duy nhất: `"Tên đăng nhập hoặc mật khẩu không đúng."`
3. **Xử lý đăng nhập thất bại:**
   - Nếu đăng nhập sai lần thứ $1 \rightarrow 4$: Tăng biến đếm `failedLoginAttempts`.
   - Nếu đạt ngưỡng 5 lần thất bại liên tiếp: Khóa tài khoản trong thời gian định cấu hình (mặc định 15 phút), ghi nhật ký an ninh vào `SecurityAuditLog`.
4. **Xử lý đăng nhập thành công:**
   - Reset `failedLoginAttempts = 0`, xóa mốc khóa `accountLockedUntil`.
   - Cấp phát cặp token: **Access Token** (JWT, thời hạn ngắn 15 phút, chứa username, roles, tokenVersion) và **Refresh Token** (Lưu trong DB và trả về qua HttpOnly Cookie an toàn).

### B. Chính sách Mật khẩu (Password Policy)
Mật khẩu người dùng bắt buộc thỏa mãn toàn bộ tiêu chí an toàn (kiểm tra bởi `PasswordPolicy`):
- Độ dài tối thiểu 12 ký tự, tối đa 72 ký tự (giới hạn an toàn của thuật toán băm BCrypt).
- Chứa ít nhất một ký tự viết hoa (`A-Z`).
- Chứa ít nhất một ký tự viết thường (`a-z`).
- Chứa ít nhất một chữ số (`0-9`).
- Chứa ít nhất một ký tự đặc biệt (`!@#$%^&*()_+-=[]{}|;:,.<>?`).

---

## 4.2. Nghiệp vụ Tiếp nhận & Khởi tạo Sự cố (Incident Ingestion & SLA Calculation)

### A. Khởi tạo Sự cố Mới
1. **Người thực hiện:** Mọi tài khoản có quyền `REPORTER`, `HELPDESK`, `ANALYST`, `MANAGER`, `ADMIN`.
2. **Quy tắc sinh mã sự cố tự động (Incident Code):**
   - Sinh mã duy nhất dạng: `INC-YYYY-XXXXXX` (Trong đó `YYYY` là năm hiện tại, `XXXXXX` là số thứ tự 6 chữ số tăng dần từ PostgreSQL Sequence). Ví dụ: `INC-2026-000001`.
3. **Quy tắc tính toán thời hạn SLA tự động:**
   Hạn xử lý và hạn tiếp nhận ban đầu dựa vào mức ước lượng hoặc mặc định theo danh mục. Đây là cấu hình mẫu của đồ án. Mức chính thức ở bước phân loại cập nhật hạn xử lý từ đầu lượt, giữ nguyên hạn tiếp nhận.
   | Mức độ (Severity) | Thời hạn Giải quyết (`resolveDueAt`) | Thời hạn Tiếp nhận (`ackDueAt`) | Công thức tính tiếp nhận |
   | :--- | :--- | :--- | :--- |
   | **CRITICAL** | $4 \text{ giờ}$ | $1 \text{ giờ}$ | $\max(1, \text{ResolveHours} / 4)$ |
   | **HIGH** | $24 \text{ giờ}$ | $6 \text{ giờ}$ | $\max(1, \text{ResolveHours} / 4)$ |
   | **MEDIUM** | $48 \text{ giờ}$ | $12 \text{ giờ}$ | $\max(1, \text{ResolveHours} / 4)$ |
   | **LOW** | $72 \text{ giờ}$ | $18 \text{ giờ}$ | $\max(1, \text{ResolveHours} / 4)$ |

4. **Tự động gắn Playbook Tasks khi xác nhận phân loại:**
   Hệ thống gắn các đầu việc bắt buộc theo danh mục đã xác nhận. Nhiệm vụ thêm thủ công là tùy chọn. Khi đổi danh mục, nhiệm vụ mẫu cũ được giữ để truy vết:
   - *Phishing:* (1) Cô lập email nghi ngờ $\rightarrow$ (2) Block sender/domain $\rightarrow$ (3) Reset mật khẩu tài khoản $\rightarrow$ (4) Kiểm tra mailbox rules.
   - *Mã độc / Malware:* (1) Cô lập thiết bị $\rightarrow$ (2) Quét EDR/antivirus $\rightarrow$ (3) Thu thập hash mẫu $\rightarrow$ (4) Kiểm tra lateral movement.
   - *Rò rỉ dữ liệu:* (1) Khoanh vùng dữ liệu lộ lọt $\rightarrow$ (2) Vô hiệu hóa tài khoản $\rightarrow$ (3) Đánh giá phạm vi $\rightarrow$ (4) Báo cáo Manager.
   - *Truy cập trái phép:* (1) Vô hiệu hóa phiên đăng nhập $\rightarrow$ (2) Reset xác thực $\rightarrow$ (3) Rà soát access log $\rightarrow$ (4) Kiểm tra cấu hình.
5. **Thông báo tức thời:**
   - Gửi email xác nhận tiếp nhận đến `reportedBy`.
   - Gửi email thông báo đến Helpdesk theo phòng ban ghi nhận lúc tạo hồ sơ. Ca không có phòng ban vào hàng tiếp nhận chung.
   - Phát sự kiện WebSocket qua kênh `/topic/incidents` để cập nhật Dashboard trực tiếp.

---

## 4.3. Nghiệp vụ Phân loại Sơ bộ & Điều phối Phân công (Triage & Assignment)

### A. Phân loại Sơ bộ (Triage)
- Đội ngũ Helpdesk kiểm tra tính hợp lệ của thông tin khai báo.
- Chuyển trạng thái từ `NEW` $\rightarrow$ `TRIAGE`.
- Khi chuyển sang `TRIAGE`, hệ thống ghi nhận `acknowledgedAt = now()` để tính thời gian tiếp nhận và đối chiếu Ack SLA.
- Helpdesk, Manager hoặc Admin xác nhận danh mục, mức độ, hệ thống ảnh hưởng và căn cứ qua `PATCH /api/incidents/{id}/triage`. Xác nhận từ `NEW` đồng thời tiếp nhận hồ sơ. `triagedAt` phân biệt hồ sơ đã xác nhận với hồ sơ mới được tiếp nhận.
- Hồ sơ trùng liên kết đến hồ sơ gốc được tạo trước. Manager hoặc Admin đóng với kết luận `DUPLICATE`. Trước khi điều tra, hồ sơ cần được phân loại, có Analyst đang hoạt động và không còn gắn cờ trùng.

### B. Điều phối & Phân công Chuyên viên (Assignment)
1. **Thẩm quyền phân công:**
   - `HELPDESK`: Chỉ được phân công ca `NEW` hoặc `TRIAGE` thuộc hàng tiếp nhận cùng phòng ban.
   - `MANAGER` / `ADMIN`: Có quyền phân công hoặc tái phân công, trừ hồ sơ đang chờ duyệt hoặc đã đóng.
2. **Quy tắc chọn người xử lý:**
   - Tài khoản được phân công bắt buộc phải có vai trò `ROLE_ANALYST` và tài khoản đang hoạt động (`enabled = true`).
   - Bàn giao các ca còn mở trước khi vô hiệu hóa theo kế hoạch, xóa hoặc gỡ vai trò Analyst. Khi cần khóa khẩn cấp, Admin ghi lý do và vô hiệu hóa ngay. Hệ thống thu hồi token, ghi audit và đưa các ca chưa đóng của tài khoản đó vào hàng cần bàn giao.
3. **Hành động hệ thống:**
   - Cập nhật trường `assigned_to` của sự cố.
   - Ghi nhật ký kiểm toán: `actionType = "ASSIGNMENT"`, lưu `oldValue` (người cũ) và `newValue` (người mới).
   - Gửi thông báo phân công vào hàng đợi cá nhân `/user/queue/notifications`. Danh sách cập nhật qua `/user/queue/incidents`.

---

## 4.4. Nghiệp vụ Điều tra, Thu thập Chứng cứ & Xử lý Kỹ thuật (Investigation & IoC Tracking)

### A. Tiến trình Điều tra & Quản lý Máy Trạng thái (State Machine)
Quy trình chuyển trạng thái được kiểm soát chặt chẽ bởi bộ xác thực `IncidentStatusTransitionValidator`:

```mermaid
stateDiagram-v2
    [*] --> NEW : Khai báo sự cố
    NEW --> TRIAGE : Helpdesk tiếp nhận
    NEW --> CLOSED : Đóng ngay (False Positive)
    TRIAGE --> INVESTIGATING : Chuyên viên bắt đầu xử lý
    TRIAGE --> CLOSED : Manager đóng
    INVESTIGATING --> CONTAINED : Đã cô lập nguy cơ
    INVESTIGATING --> RECOVERED : Đã khôi phục dịch vụ
    INVESTIGATING --> RESOLVED : Đã khắc phục triệt để
    INVESTIGATING --> TRIAGE : Quản lý yêu cầu phân loại lại
    CONTAINED --> RECOVERED : Khôi phục sau cô lập
    CONTAINED --> INVESTIGATING : Phát hiện lan rộng
    RECOVERED --> RESOLVED : Hoàn tất kiểm thử an toàn
    RECOVERED --> INVESTIGATING : Tái phát bất thường
    RESOLVED --> CLOSED : Manager thẩm định & đóng
    RESOLVED --> INVESTIGATING : Yêu cầu điều tra lại
    CLOSED --> REOPENED : Phát hiện mối đe dọa tái diễn
    REOPENED --> INVESTIGATING : Tái điều tra chuyên sâu
    REOPENED --> TRIAGE : Điều phối lại
```

### B. Quản lý Chỉ số Thỏa hiệp (IoC Management)
- Chuyên viên có thể thêm nhiều IoC thuộc các định dạng: `IPV4`, `DOMAIN`, `URL`, `MD5_HASH`, `SHA256_HASH`, `EMAIL_ADDRESS`, `FILE_PATH`.
- **Nguyên tắc không xóa vật lý (Soft-Delete):** Khi một IoC được xác định là vô hại hoặc bị loại trừ, hệ thống chuyển `status = REMOVED`, lưu thời điểm `removedAt` và danh tính `removedBy`. Mọi IoC đã ghi nhận đều lưu vết trong biên bản kiểm toán.

### C. Thuật toán Tính Điểm Rủi ro Động (Dynamic Risk Score Formula)
Hệ thống không chỉ dựa vào mức độ nghiêm trọng tĩnh (Severity) mà tự động tính toán **Điểm rủi ro (0 - 100)** thời gian thực theo công thức:

$$\text{RiskScore} = \min\Big(100,\; S_{\text{base}} + S_{\text{ioc}} + S_{\text{system}} + S_{\text{ack\_breach}} + S_{\text{resolve\_breach}}\Big)$$

Trong đó:
1. **Điểm cơ bản theo Mức độ nghiêm trọng ($S_{\text{base}}$):**
   - `LOW`: 10 điểm
   - `MEDIUM`: 25 điểm
   - `HIGH`: 50 điểm
   - `CRITICAL`: 75 điểm
2. **Điểm tích lũy theo số IoC đang hoạt động ($S_{\text{ioc}}$):**
   - Mỗi IoC ở trạng thái `ACTIVE` cộng thêm 5 điểm: $S_{\text{ioc}} = \min(15, \text{activeIoCs} \times 5)$.
3. **Điểm trọng yếu của hệ thống bị ảnh hưởng ($S_{\text{system}}$):**
   - Nếu `affectedSystem` chứa các từ khóa trọng yếu: `"core"`, `"database"`, `"payment"`, `"production"` $\rightarrow$ Cộng thêm **15 điểm**.
4. **Điểm phạt vi phạm SLA tiếp nhận ($S_{\text{ack\_breach}}$):**
   - Sự cố chưa được tiếp nhận (`acknowledgedAt == null`) và đã quá hạn `ackDueAt` $\rightarrow$ Cộng thêm **10 điểm**.
5. **Điểm phạt vi phạm SLA giải quyết ($S_{\text{resolve\_breach}}$):**
   - Sự cố chưa hoàn thành và đã vượt quá `resolveDueAt` $\rightarrow$ Cộng thêm **20 điểm**.

---

## 4.5. Nghiệp vụ Cô lập, Khắc phục & Đóng Sự cố (Containment, Resolution & Closure)

### A. Giải quyết Sự cố (`RESOLVED`)
- **Điều kiện:** Chuyên viên xử lý (`assignedTo`) hoặc Quản lý (`MANAGER`/`ADMIN`) thực hiện.
- **Điều kiện trình duyệt:** Hoàn tất toàn bộ nhiệm vụ bắt buộc và nhập tóm tắt xử lý. Có thể bỏ qua các bước trạng thái trung gian khi ca không cần cô lập hoặc khôi phục riêng.
- Manager hoặc Admin được duyệt mục bắt buộc là **Không áp dụng** kèm lý do. Mục được miễn có audit riêng. Chuyển sang `RECOVERED` yêu cầu chủ dịch vụ khác Analyst được phân công xác nhận đã kiểm tra khôi phục và đội xử lý ghi kết quả.
- **Hành động hệ thống:** Ghi nhận mốc thời gian hoàn tất kỹ thuật `resolvedAt = now()`.

### B. Thẩm định & Đóng Sự cố (`CLOSED`)
- **Phân quyền độc quyền:** Chỉ tài khoản có vai trò `MANAGER` hoặc `ADMIN` mới có quyền đóng sự cố.
- **Ràng buộc:** Chọn loại kết luận, nhập lý do duyệt, đánh giá tác động và nguyên nhân gốc hoặc lý do miễn RCA. Với ca thật mức cao, người duyệt khác người trình duyệt. Cần xác nhận khôi phục hoặc nêu lý do không cần khôi phục và tạo nhiệm vụ hậu kiểm có người phụ trách, hạn và trạng thái. Hậu kiểm có thể hoàn tất hoặc bàn giao sau khi hồ sơ đóng.
  - `TRUE_POSITIVE`: Sự cố an ninh mạng có thật và chính xác.
  - `FALSE_POSITIVE`: Cảnh báo giả mạo / Báo động nhầm từ hệ thống giám sát.
  - `BENIGN`: Hành vi bất thường nhưng là hoạt động hợp lệ của người dùng/hệ thống.
  - `NOT_APPLICABLE`: Không thuộc phạm vi xử lý của SOC.
  - `DUPLICATE`: Đã được theo dõi trong hồ sơ gốc liên kết.
- Hồ sơ chưa điều tra có thể đóng theo kết luận sàng lọc. Sự cố thật phải qua `RESOLVED`. Sàng lọc đóng sớm không tạo mốc hoàn tất kỹ thuật.
- **Hành động hệ thống:** Ghi nhận `closedAt = now()`, cập nhật `resolution_type`.
- Hồ sơ `RESOLVED` và `CLOSED` chỉ đọc đối với nghiệp vụ điều tra. Trả điều tra hoặc mở lại để sửa hồ sơ. Hệ thống vẫn hỗ trợ bảo toàn chứng cứ, xác nhận leo thang với ca chưa đóng và thực hiện hậu kiểm. Helpdesk được đọc tệp thường trong hàng tiếp nhận của mình. Reporter đọc tệp thường do mình gửi.

### C. Mở lại Sự cố (`REOPENED`)
- Manager hoặc Admin mở lại khi có dấu hiệu tái diễn hoặc cần điều tra bổ sung và phải ghi lý do.
- Hệ thống lưu lượt trước vào `incident_cycles`, tạo số lượt và hạn xử lý mới. Hạn tiếp nhận đầu tiên được giữ lại. Các bước bắt buộc được làm lại và có nhật ký đặt lại checklist.
- Nếu kết luận trước không phải sự cố thật, cần phân loại lại. Người xử lý đủ điều kiện được giữ. Ca mất người xử lý cần phân công lại trước khi điều tra.

---

## 4.6. Nghiệp vụ Tự động Giám sát SLA & Leo thang Cảnh báo (Automated SLA Escalation)

Khi ca được xác nhận `CRITICAL` hoặc nâng lên `CRITICAL` trong lúc điều tra, hệ thống tạo yêu cầu xác nhận leo thang và thông báo ngay sau khi lưu. Người nhận gồm trực theo cấu hình, Analyst và chủ dịch vụ nếu có. Manager là phương án dự phòng khi chưa cấu hình trực phù hợp. Nếu sau 15 phút chưa có xác nhận, lần quét kế tiếp gửi nhắc email cho nhóm xử lý và Manager. Chuyển mức độ trong quá trình xử lý giữ nguyên trạng thái và không gia hạn SLA. Chỉ Manager/Admin được hạ mức độ.

Hệ thống triển khai một tác vụ nền tự động (`SlaMonitorJob`) chạy định kỳ **15 phút/lần** (900.000 ms).

```mermaid
flowchart TD
    Start([Bắt đầu lượt quét 15 phút]) --> LockCheck{Lấy Distributed Lock thành công?}
    LockCheck -- Không --> Skip[Bỏ qua - Đang có Replica khác thực thi]
    LockCheck -- Có --> ScanACK[Quét sự cố SLA Tiếp nhận]

    ScanACK --> CheckAckWarn{Cách hạn ACK <= 2h?}
    CheckAckWarn -- Đúng --> SendAckWarn[Gửi mail ACK_WARNING tới Helpdesk & Analyst]

    ScanACK --> CheckAckBreach{Đã quá hạn ACK?}
    CheckAckBreach -- Đúng --> SendAckBreach[Gửi mail ACK_BREACHED tới Helpdesk, Analyst & MANAGER]

    SendAckBreach --> ScanResolve[Quét sự cố SLA Giải quyết]
    CheckAckWarn -- Sai --> ScanResolve

    ScanResolve --> CheckResWarn{Cách hạn RESOLVE <= 2h?}
    CheckResWarn -- Đúng --> SendResWarn[Gửi mail RESOLVE_WARNING tới Analyst]

    ScanResolve --> CheckResBreach{Đã quá hạn RESOLVE?}
    CheckResBreach -- Đúng --> SendResBreach[Gửi mail RESOLVE_BREACHED tới Analyst & MANAGER]

    SendResWarn --> End([Kết thúc lượt quét])
    SendResBreach --> End
```

### Các Cấp độ Cảnh báo & Ma trận Leo thang (Escalation Matrix):
1. **`ACK_WARNING`:** Sự cố ở trạng thái `NEW`, chưa tiếp nhận và thời hạn còn lại $\le 2\text{ giờ}$.
   - *Đối tượng nhận:* Chuyên viên tiếp nhận `HELPDESK` và Chuyên viên được gán (nếu có).
2. **`ACK_BREACHED`:** Sự cố đã vượt quá thời hạn tiếp nhận (`now > ackDueAt`).
   - *Cơ chế leo thang:* Gửi thông báo đến `HELPDESK` và **leo thang khẩn cấp lên Quản lý SOC (`MANAGER`)**.
3. **`RESOLVE_WARNING`:** Sự cố chưa giải quyết và thời hạn giải quyết còn lại $\le 2\text{ giờ}$.
   - *Đối tượng nhận:* Chuyên viên được phân công (`assignedTo`).
4. **`RESOLVE_BREACHED`:** Sự cố vi phạm thời hạn giải quyết cam kết (`now > resolveDueAt`).
   - *Cơ chế leo thang:* Gửi email cảnh báo vi phạm trực tiếp đến chuyên viên và **leo thang đến toàn bộ Quản lý SOC (`MANAGER`)**.

---

## 4.7. Nghiệp vụ Kiểm tra Tính toàn vẹn Nhật ký

Đội điều tra đăng ký tệp cần bảo toàn với nguồn và thời điểm thu thập. Hệ thống ghi audit, lưu SHA-256 và đối chiếu khi tải. Tệp chứng cứ chỉ đội điều tra được xem và không thể gỡ qua ứng dụng. Chính sách lưu giữ và kho lưu trữ bất biến là phần triển khai hạ tầng.

Mọi thao tác thay đổi trạng thái, bình luận hoặc phân công đều tạo ra một bản ghi trong `IncidentLog` theo cơ chế chuỗi băm:

### Thuật toán Tạo Chuỗi Băm SHA-256 (`IncidentAuditService`):
1. Truy vấn mã băm `previousHash` của bản ghi log gần nhất thuộc cùng sự cố đó. (Nếu là log đầu tiên, `previousHash = ""`).
2. Tập hợp chuỗi payload tiêu chuẩn:
   $$\text{Payload} = \text{previousHash} \mathbin{\Vert} \text{incidentId} \mathbin{\Vert} \text{actorId} \mathbin{\Vert} \text{actionType} \mathbin{\Vert} \text{oldValue} \mathbin{\Vert} \text{newValue} \mathbin{\Vert} \text{note} \mathbin{\Vert} \text{createdAt}$$
3. Tính toán mã băm bản ghi:
   $$\text{recordHash} = \text{HexEncode}\Big(\text{SHA-256}(\text{Payload})\Big)$$
4. Lưu bản ghi xuống cơ sở dữ liệu. API kiểm tra toàn vẹn tính lại chuỗi băm và báo vị trí không khớp nếu nội dung hoặc thứ tự bản ghi bị thay đổi. Cơ chế này không ngăn một quản trị viên cơ sở dữ liệu có toàn quyền xóa hoặc tính lại toàn bộ chuỗi; muốn chống lại tình huống đó cần thêm chữ ký số hoặc lưu bản neo băm ở hệ thống độc lập.

### Mã hóa Dữ liệu Nhạy cảm Lưu trữ (Data-at-Rest Encryption):
- Cột `description` trong bảng `incidents` được cấu hình `@Convert(converter = EncryptedStringConverter.class)`.
- Dữ liệu được mã hóa bằng thuật toán **AES-GCM (Galois/Counter Mode) 256-bit** với Initialization Vector (IV) ngẫu nhiên 12-byte và Authentication Tag 128-bit, đảm bảo cả tính bí mật và tính toàn vẹn dữ liệu.

---

## 4.8. Nghiệp vụ Đo lường Hiệu năng SOC, Thống kê & Xuất Báo cáo

### A. Dashboard thống kê
Hệ thống cung cấp các chỉ số phục vụ theo dõi vận hành:
- **SLA Compliance Rate (%):** Tỷ lệ lượt có hạn xử lý và hoàn tất kỹ thuật đúng hạn trong kỳ, kể cả lượt đã được lưu khi mở lại. Hồ sơ đã kết luận ngoài phạm vi xử lý kỹ thuật được loại khỏi mẫu này.
- **Thời gian xử lý trung bình (MTTR):** Tính từ đầu lượt đến `resolvedAt`, chọn mẫu theo ngày hoàn tất kỹ thuật. Hàng chờ duyệt đã có mốc kỹ thuật nên có thể được tính.
- **Theo dõi SLA:** Hồ sơ được khai báo trong kỳ được phân biệt đang chờ trong hạn, đã hoàn tất đúng hạn và trễ hạn. MTTA đo từ lúc tạo đến tiếp nhận lần đầu.
- **Ca tồn tại thời điểm hiện tại:** Đếm toàn bộ ca chưa đóng, ca đang quá hạn và ca cần bàn giao, kể cả hồ sơ tạo trước kỳ đang lọc. MTTA sử dụng các hồ sơ khai báo trong kỳ có mốc tiếp nhận. MTTR và tỷ lệ hoàn tất đúng SLA sử dụng lượt hoàn tất trong kỳ. Giao diện hiển thị cỡ mẫu hoặc trạng thái chưa có mẫu.
- **Resolution Breakdown:** Phân bổ kết luận xử lý như `TRUE_POSITIVE`, `FALSE_POSITIVE`, `BENIGN` và `NOT_APPLICABLE`, phục vụ đánh giá chất lượng đầu vào sự cố.
- **Phân bố sự cố theo thời gian:** Biểu đồ xu hướng số lượng sự cố theo ngày trong phạm vi Tuần, Tháng hoặc Năm.

### B. Nghiệp vụ Xuất Báo cáo (Report Exporting)
Hỗ trợ quản lý xuất dữ liệu sự cố phục vụ báo cáo ban lãnh đạo:
- **Xuất tệp Microsoft Excel (`.xlsx`):** Chứa mã sự cố, tiêu đề, mức độ, trạng thái, người báo cáo, người xử lý, ngày tạo và ngày đóng.
- **Xuất tệp PDF (`.pdf`):** Trình bày danh sách sự cố theo bảng ngang và nhúng font Unicode để hiển thị tiếng Việt.

---

# 5. MA TRẬN PHÂN QUYỀN TRUY CẬP (RBAC MATRIX)

Ký hiệu:
- **C** (Create) — Khởi tạo
- **R** (Read) — Xem thông tin
- **U** (Update) — Chỉnh sửa
- **D** (Delete / Remove) — Xóa hoặc gỡ bỏ
- **`own`** — Chỉ áp dụng trên sự cố do chính mình báo cáo hoặc được giao xử lý.

| Chức năng / Hành vi Nghiệp vụ | ADMIN | MANAGER | HELPDESK | ANALYST | REPORTER |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Khai báo sự cố mới (`POST /api/incidents`)** | C | C | C | C | C |
| **Xem danh sách sự cố** | R (Tất cả) | R (Tất cả) | R (Hàng tiếp nhận cùng phòng ban) | R (Được giao hoặc tự báo cáo) | R (Tự báo cáo) |
| **Xem hồ sơ kỹ thuật và nhật ký nội bộ** | R | R | ❌ | R (Được giao) | ❌ |
| **Xem khai báo ban đầu và tiến độ** | R | R | R (Hàng tiếp nhận) | R (Được giao hoặc tự báo cáo) | R (Tự báo cáo) |
| **Cập nhật tiêu đề / mô tả sự cố** | U | U | ❌ | U (`own` gán) | ❌ |
| **Tiếp nhận và xác nhận phân loại** | U | U | U | ❌ | ❌ |
| **Phân công chuyên viên (`Assign`)** | U | U | U (Khi New/Triage) | ❌ | ❌ |
| **Chuyển trạng thái xử lý (`INVESTIGATING`, `CONTAINED`, `RESOLVED`)** | U | U | ❌ | U (`own` gán) | ❌ |
| **Đóng sự cố (`CLOSED`) & Đánh giá kết luận** | U | U | ❌ | ❌ | ❌ |
| **Mở lại sự cố (`REOPENED`)** | U | U | ❌ | ❌ | ❌ |
| **Thêm chỉ số thỏa hiệp IoC** | C | C | ❌ | C (`own` gán) | ❌ |
| **Gỡ bỏ IoC (`Soft-remove`)** | D | D | ❌ | D (`own` gán) | ❌ |
| **Cập nhật Checklist / Playbook Tasks** | U | U | ❌ | U (`own` gán) | ❌ |
| **Bình luận kỹ thuật (`Add Comment`)** | C | C | ❌ | C (`own` gán) | ❌ |
| **Tải lên & Tải về tệp hồ sơ đang xử lý** | C, R | C, R | R | C, R (được giao hoặc tự báo cáo) | C, R (tự báo cáo) |
| **Xem Dashboard & Thống kê SLA** | R | R | ❌ | ❌ | ❌ |
| **Xuất báo cáo Excel / PDF** | R | R | ❌ | ❌ | ❌ |
| **Quản trị người dùng & Phân vai trò** | C, R, U, D | ❌ | ❌ | ❌ | ❌ |
| **Khóa / Mở khóa tài khoản** | U | ❌ | ❌ | ❌ | ❌ |

---

# 6. BẢNG TẬP HỢP CÁC QUY TẮC NGHIỆP VỤ (BUSINESS RULES CATALOG)

| Mã quy tắc | Tên quy tắc nghiệp vụ | Định nghĩa chi tiết |
| :--- | :--- | :--- |
| **BR-01** | **Sinh mã sự cố tự động** | Mã sự cố được sinh tự động theo định dạng `INC-YYYY-XXXXXX` sử dụng sequence cơ sở dữ liệu. Không cho phép người dùng tự nhập hoặc sửa mã này. |
| **BR-02** | **Tính toán hạn cam kết SLA** | Khi sự cố được tạo, hạn giải quyết `resolveDueAt` được tính bằng thời điểm tạo cộng số giờ SLA tương ứng với mức độ nghiêm trọng: Critical (4h), High (24h), Medium (48h), Low (72h). Hạn tiếp nhận `ackDueAt` bằng $\max(1, \text{resolveHours} / 4)$. |
| **BR-03** | **Tự động áp dụng Playbook** | Xác nhận phân loại gắn checklist bắt buộc theo danh mục. |
| **BR-04** | **Ủy quyền chuyển tiếp trạng thái** | Chỉ `MANAGER`/`ADMIN` mới được phép đóng sự cố (`CLOSED`), mở lại (`REOPENED`) hoặc duyệt kết luận. `HELPDESK` chỉ được chuyển từ `NEW` sang `TRIAGE`. `ANALYST` chỉ được chuyển trạng thái của sự cố được phân công cho mình. |
| **BR-05** | **Ghi chú khi chuyển trạng thái** | Tối đa 2.000 ký tự. Bắt buộc khi trình duyệt, đóng, mở lại, trả về điều tra hoặc trả về phân loại. |
| **BR-06** | **Thẩm định kết luận đóng sự cố** | Bắt buộc kết luận, tác động, nguyên nhân hoặc lý do miễn RCA. Ca thật mức cao hoặc nghiêm trọng cần ghi hậu kiểm. |
| **BR-07** | **Điều kiện người được phân công** | Tài khoản nhận phân công xử lý sự cố bắt buộc phải có vai trò `ROLE_ANALYST` và cờ trạng thái `enabled = true`. |
| **BR-08** | **Quyền hạn phân công của Helpdesk** | Helpdesk chỉ có thể thực hiện phân công khi sự cố đang ở trạng thái `NEW` hoặc `TRIAGE`. Khi sự cố đã bước vào điều tra (`INVESTIGATING` trở đi), quyền tái phân công thuộc về Manager hoặc Admin. |
| **BR-09** | **Tính toàn vẹn nhật ký chuỗi băm** | Các hành động nghiệp vụ làm thay đổi sự cố phải ghi nhận vào `IncidentLog` kèm mã băm SHA-256 liên kết với bản ghi trước. Ứng dụng không cung cấp chức năng cập nhật hoặc xóa nhật ký. |
| **BR-10** | **Bảo toàn lịch sử IoC** | Không xóa vật lý IoC khỏi cơ sở dữ liệu. Khi gỡ bỏ, chỉ chuyển trạng thái sang `REMOVED` và lưu danh tính người gỡ cùng thời điểm gỡ. |
| **BR-11** | **Mã hóa dữ liệu nhạy cảm** | Trường thông tin mô tả chi tiết sự cố (`description`) bắt buộc phải được mã hóa chuẩn AES-GCM 256-bit trước khi lưu xuống đĩa dữ liệu. |
| **BR-12** | **Giới hạn đăng nhập sai** | Tài khoản bị khóa 15 phút sau 5 lần đăng nhập sai. Bộ đếm IP cục bộ chặn 15 phút sau 10 lần sai. Lỗi xác thực trả về cùng một thông báo để hạn chế liệt kê tài khoản. |
| **BR-13** | **Chính sách mật khẩu an toàn** | Mật khẩu tài khoản phải có độ dài từ 12 đến 72 ký tự, bao gồm ít nhất một chữ hoa, một chữ thường, một chữ số và một ký tự đặc biệt. |
| **BR-14** | **Chống gửi lặp cảnh báo SLA** | Mỗi tổ hợp sự cố, lượt xử lý, loại cảnh báo và người nhận được ghi nhận một lần sau khi gửi thành công. Cảnh báo tiếp nhận chỉ áp dụng cho lượt đầu. |
| **BR-15** | **Khóa tiến trình quét SLA phân tán** | Tác vụ quét SLA ngầm định kỳ phải thu được Scheduler Lock cấp cơ sở dữ liệu trước khi thực thi để tránh xung đột dữ liệu giữa nhiều phiên bản máy chủ. |
| **BR-16** | **Tính điểm rủi ro động** | Điểm rủi ro của sự cố được tính động từ 0 đến 100 điểm, tự động tăng khi có nhiều IoC hoạt động, liên quan đến hệ thống máy chủ cốt lõi hoặc khi vi phạm thời gian SLA. |
| **BR-17** | **Bảo vệ refresh token** | Refresh token được truyền qua cookie `HttpOnly`, cấu hình `SameSite=Strict` mặc định và được xoay vòng sau mỗi lần làm mới thành công. Mỗi người dùng chỉ có một bản ghi refresh token đang hoạt động. |
| **BR-18** | **Giới hạn phạm vi xem sự cố** | Analyst được giao và cấp quản lý xem hồ sơ kỹ thuật. Reporter xem bản khai báo gốc và tiến độ. Helpdesk xem hàng tiếp nhận theo phòng ban. Chủ dịch vụ và người trực chỉ nhận quyền phối hợp theo ca. Tương quan IoC được lọc theo quyền xem kỹ thuật. |
| **BR-19** | **Điều kiện bắt đầu và kết thúc xử lý** | Điều tra yêu cầu đã xác nhận phân loại và có Analyst đang hoạt động. Trình duyệt yêu cầu hoàn thành checklist bắt buộc. |
| **BR-20** | **Bảo vệ hồ sơ đã trình duyệt** | Không sửa hồ sơ chờ duyệt hoặc đã đóng. Manager/Admin phải đưa về điều tra hoặc mở lại. |
| **BR-21** | **Bàn giao sự cố mở** | Vô hiệu hóa theo kế hoạch và gỡ vai trò Analyst cần bàn giao trước. Khóa khẩn cấp thu hồi token trước và đưa ca mở vào hàng phân công lại. |
| **BR-23** | **Bảo toàn tệp chứng cứ** | Lưu nguồn, thời điểm thu thập và mã băm. Chặn gỡ tệp chứng cứ và đối chiếu mã băm khi tải. |
| **BR-24** | **Leo thang ca nghiêm trọng** | Xác nhận hoặc nâng mức `CRITICAL` tạo thông báo ngay. Người nhận có thể xác nhận. Ca thật đã leo thang cần xác nhận trước khi đóng. |
| **BR-25** | **Kiểm tra khôi phục và hậu kiểm** | Chủ dịch vụ xác nhận khôi phục. Với ca thật mức cao, người trình duyệt và người đóng khác nhau. Nhiệm vụ hậu kiểm có người phụ trách, hạn và kết quả riêng. |
| **BR-22** | **Giữ lịch sử xử lý** | Lưu lượt đã đóng trước khi mở lại. Tính hạn, ghi nhật ký và chống gửi lặp theo lượt mới. |

---
