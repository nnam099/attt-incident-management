package com.attt.incident.controller;

import com.attt.incident.BaseIntegrationTest;
import com.attt.incident.dto.IncidentCreateRequest;
import com.attt.incident.dto.StatusUpdateRequest;
import com.attt.incident.entity.*;
import com.attt.incident.repository.IncidentCategoryRepository;
import com.attt.incident.repository.IncidentRepository;
import com.attt.incident.repository.RoleRepository;
import com.attt.incident.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class IncidentControllerIntegrationTest extends BaseIntegrationTest {

    @TempDir
    static Path testUploadDir;

    @DynamicPropertySource
    static void configureAttachmentStorage(DynamicPropertyRegistry registry) {
        registry.add("app.upload.dir", () -> testUploadDir.toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private IncidentCategoryRepository categoryRepository;

    @Autowired
    private IncidentRepository incidentRepository;
    @Autowired
    private com.attt.incident.repository.IncidentAttachmentRepository attachmentRepository;

    private Long testCategoryId;
    private User reporter1User;
    private User reporter2User;
    private User analyst1User;
    private User analyst2User;
    private User helpdeskUser;
    private User managerUser;

    @BeforeEach
    void setUpFixtures() {
        Role reporterRole = getOrCreateRole(RoleName.REPORTER);
        Role analystRole = getOrCreateRole(RoleName.ANALYST);
        Role helpdeskRole = getOrCreateRole(RoleName.HELPDESK);
        Role managerRole = getOrCreateRole(RoleName.MANAGER);
        Role adminRole = getOrCreateRole(RoleName.ADMIN);

        reporter1User = getOrCreateUser("reporter1", "reporter1@example.test", reporterRole, "Lê Hoàng Anh");
        reporter2User = getOrCreateUser("reporter2", "reporter2@example.test", reporterRole, null);
        analyst1User = getOrCreateUser("analyst1", "analyst1@example.test", analystRole, "Phạm Gia Huy");
        analyst2User = getOrCreateUser("analyst2", "analyst2@example.test", analystRole, null);
        helpdeskUser = getOrCreateUser("helpdesk1", "helpdesk1@example.test", helpdeskRole, "Trần Minh Quân");
        managerUser = getOrCreateUser("manager1", "manager1@example.test", managerRole, "Nguyễn Thu Trang");
        getOrCreateUser("admin-flow", "admin-flow@example.test", adminRole, null);

        IncidentCategory category = categoryRepository.findAll().stream()
                .filter(c -> "Hệ thống / Phần mềm".equals(c.getName()))
                .findFirst()
                .orElseGet(() -> categoryRepository.save(IncidentCategory.builder()
                        .name("Hệ thống / Phần mềm")
                        .description("Lỗi hệ thống hoặc phần mềm")
                        .defaultSeverity(IncidentSeverity.MEDIUM)
                        .build()));
        testCategoryId = category.getId();
    }

    private Role getOrCreateRole(RoleName name) {
        return roleRepository.findByName(name)
                .orElseGet(() -> roleRepository.save(new Role(null, name, name.name())));
    }

    private User getOrCreateUser(String username, String email, Role role, String fullName) {
        return userRepository.findByUsername(username)
                .orElseGet(() -> userRepository.save(User.builder()
                        .username(username)
                        .password("unused-in-mock-test")
                        .email(email)
                        .fullName(fullName)
                        .roles(Set.of(role))
                        .enabled(true)
                        .build()));
    }

    private Incident createTestIncident(User reporter, User assignee, IncidentStatus status) {
        return incidentRepository.save(Incident.builder()
                .incidentCode("INC-TEST-" + System.nanoTime())
                .title("Sự cố test " + System.currentTimeMillis())
                .description("Mô tả sự cố test")
                .category(categoryRepository.findById(testCategoryId).orElseThrow())
                .severity(IncidentSeverity.HIGH)
                .status(status)
                .reportedBy(reporter)
                .assignedTo(assignee)
                .build());
    }

    @ParameterizedTest
    @ValueSource(strings = {"REPORTER", "MANAGER"})
    void onlyUploaderOrManagerCanRemoveAnAttachment(String removerRole) throws Exception {
        Incident incident = createTestIncident(reporter1User, analyst1User, IncidentStatus.NEW);
        Incident anotherIncident = createTestIncident(reporter1User, analyst1User, IncidentStatus.NEW);
        var reporter = user("reporter1").roles("REPORTER");
        var assignedAnalyst = user("analyst1").roles("ANALYST");
        var manager = user("manager1").roles("MANAGER");
        var remover = removerRole.equals("REPORTER") ? reporter : manager;
        byte[] text = "Dòng 1\nDòng 2".getBytes(StandardCharsets.UTF_8);
        String incidentAttachments = "/api/incidents/" + incident.getId() + "/attachments";

        String response = mockMvc.perform(multipart(incidentAttachments)
                        .file(new MockMultipartFile("file", "minh-chung.txt", MediaType.TEXT_PLAIN_VALUE, text))
                        .with(reporter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canRemove").value(true))
                .andExpect(jsonPath("$.uploadedByFullName").value("Lê Hoàng Anh"))
                .andReturn().getResponse().getContentAsString();
        long attachmentId = objectMapper.readTree(response).get("id").asLong();
        var storedFile = java.nio.file.Path.of(attachmentRepository.findById(attachmentId).orElseThrow().getStoragePath());
        String removalPath = incidentAttachments + "/" + attachmentId;
        String downloadPath = "/api/attachments/" + attachmentId + "/download";

        mockMvc.perform(get(downloadPath).with(user("helpdesk1").roles("HELPDESK")))
                .andExpect(status().isOk());
        mockMvc.perform(multipart(incidentAttachments)
                        .file(new MockMultipartFile("file", "minh-chung.txt", MediaType.TEXT_PLAIN_VALUE, text))
                        .with(user("helpdesk1").roles("HELPDESK")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(incidentAttachments).with(assignedAnalyst))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].canRemove").value(false));
        mockMvc.perform(get(incidentAttachments).with(remover))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].canRemove").value(true));
        mockMvc.perform(delete(removalPath).with(assignedAnalyst))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/incidents/{id}/attachments/{attachmentId}", anotherIncident.getId(), attachmentId)
                        .with(manager))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(downloadPath).with(assignedAnalyst))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.TEXT_PLAIN))
                .andExpect(content().bytes(text));
        org.junit.jupiter.api.Assertions.assertTrue(Files.isRegularFile(storedFile));

        mockMvc.perform(delete(removalPath).with(remover)).andExpect(status().isNoContent());
        mockMvc.perform(get(incidentAttachments).with(reporter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get(downloadPath).with(reporter)).andExpect(status().isNotFound());
        mockMvc.perform(delete(removalPath).with(remover)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/incidents/{id}/logs", incident.getId()).with(manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].actionType").value("ATTACHMENT_REMOVED"))
                .andExpect(jsonPath("$[1].oldValue").value("minh-chung.txt"))
                .andExpect(jsonPath("$[1].actor").value(removerRole.equals("REPORTER") ? "reporter1" : "manager1"));
        org.junit.jupiter.api.Assertions.assertFalse(Files.exists(storedFile));
    }

    @Test
    @WithMockUser(username = "reporter1", roles = {"REPORTER"})
    void createIncident_Success() throws Exception {
        IncidentCreateRequest request = new IncidentCreateRequest();
        request.setTitle("Lỗi kết nối CSDL");
        request.setDescription("Không thể query data từ bảng users");
        request.setSeverity(IncidentSeverity.HIGH);
        request.setCategoryId(testCategoryId);

        com.fasterxml.jackson.databind.node.ObjectNode payload = objectMapper.valueToTree(request);
        payload.put("detectedAt", "2026-01-21T10:00:00");
        mockMvc.perform(post("/api/incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Lỗi kết nối CSDL"))
                .andExpect(jsonPath("$.severity").value("HIGH"))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.reportedByUsername").value("reporter1"))
                .andExpect(jsonPath("$.reportedByFullName").value("Lê Hoàng Anh"))
                .andExpect(jsonPath("$.detectedAt").value("2026-01-21T10:00:00+07:00"));
    }

    @Test
    @WithMockUser(username = "reporter1", roles = {"REPORTER"})
    void createIncident_ValidationFailed() throws Exception {
        IncidentCreateRequest request = new IncidentCreateRequest();
        // Thiếu title, description, categoryId

        mockMvc.perform(post("/api/incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.categoryId").exists())
                .andExpect(jsonPath("$.errors.severity").doesNotExist());
    }

    @Test
    void unauthenticatedRequest_Returns401Json() throws Exception {
        mockMvc.perform(get("/api/incidents")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.stackTrace").doesNotExist());
    }

    @Test
    void malformedToken_Returns401Json() throws Exception {
        mockMvc.perform(get("/api/incidents")
                        .header("Authorization", "Bearer invalid-malformed-token-string")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    @WithMockUser(username = "reporter1", roles = {"REPORTER"})
    void invalidStatusFilterReturns400InsteadOf500() throws Exception {
        mockMvc.perform(get("/api/incidents")
                        .param("status", "NOT_A_STATUS")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Tham số 'status' không hợp lệ"));
    }

    @Test
    @WithMockUser(username = "reporter1", roles = {"REPORTER"})
    void authenticatedUser_InsufficientPermissions_Returns403Json() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.stackTrace").doesNotExist());
    }

    @Test
    @WithMockUser(username = "reporter1", roles = {"REPORTER"})
    void reporterCanViewOwnIncident() throws Exception {
        Incident incident = createTestIncident(reporter1User, null, IncidentStatus.NEW);

        mockMvc.perform(get("/api/incidents/" + incident.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(incident.getId()))
                .andExpect(jsonPath("$.reportedByUsername").value("reporter1"));
    }

    @Test
    @WithMockUser(username = "reporter2", roles = {"REPORTER"})
    void reporterCannotViewAnotherReportersIncident() throws Exception {
        Incident incident = createTestIncident(reporter1User, null, IncidentStatus.NEW);

        mockMvc.perform(get("/api/incidents/" + incident.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "analyst1", roles = {"ANALYST"})
    void analystCanViewAndListIncidentTheyReportedBeforeAssignment() throws Exception {
        Incident incident = createTestIncident(analyst1User, null, IncidentStatus.NEW);

        mockMvc.perform(get("/api/incidents/" + incident.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(incident.getId()));

        mockMvc.perform(get("/api/incidents")
                        .param("q", incident.getIncidentCode())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(incident.getId()));
    }

    @Test
    @WithMockUser(username = "analyst1", roles = {"ANALYST"})
    void mineFilterSeparatesAssignedCasesFromOwnReports() throws Exception {
        Incident assigned = createTestIncident(reporter1User, analyst1User, IncidentStatus.INVESTIGATING);
        Incident reported = createTestIncident(analyst1User, null, IncidentStatus.NEW);

        mockMvc.perform(get("/api/incidents").param("mine", "ASSIGNED").param("q", assigned.getIncidentCode()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(assigned.getId()));
        mockMvc.perform(get("/api/incidents").param("mine", "ASSIGNED").param("q", reported.getIncidentCode()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(get("/api/incidents").param("mine", "REPORTED").param("q", reported.getIncidentCode()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(reported.getId()));
    }

    @Test
    @WithMockUser(username = "analyst2", roles = {"ANALYST"})
    void analystCannotManageUnassignedIncident() throws Exception {
        Incident incident = createTestIncident(reporter1User, analyst1User, IncidentStatus.INVESTIGATING);

        mockMvc.perform(post("/api/incidents/" + incident.getId() + "/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Analyst2 cố tình can thiệp trái phép\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "helpdesk1", roles = {"HELPDESK"})
    void validWorkflowTransition_Success() throws Exception {
        Incident incident = createTestIncident(reporter1User, null, IncidentStatus.NEW);

        StatusUpdateRequest request = new StatusUpdateRequest();
        request.setNewStatus(IncidentStatus.TRIAGE);
        request.setNote("Helpdesk tiếp nhận và bắt đầu phân loại");

        mockMvc.perform(patch("/api/incidents/" + incident.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TRIAGE"));
    }

    @Test
    @WithMockUser(username = "manager1", roles = {"MANAGER"})
    void invalidWorkflowTransition_JumpToResolved_Returns400() throws Exception {
        Incident incident = createTestIncident(reporter1User, null, IncidentStatus.NEW);

        StatusUpdateRequest request = new StatusUpdateRequest();
        request.setNewStatus(IncidentStatus.RESOLVED);
        request.setNote("Cố tình nhảy cóc từ NEW sang RESOLVED");

        mockMvc.perform(patch("/api/incidents/" + incident.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void incidentMovesThroughReporterHelpdeskAnalystManagerAndAdminAudit() throws Exception {
        IncidentCreateRequest create = new IncidentCreateRequest();
        create.setTitle("Cảnh báo đăng nhập bất thường");
        create.setDescription("Phát hiện nhiều lần đăng nhập thất bại");
        create.setCategoryId(testCategoryId);
        create.setSeverity(IncidentSeverity.HIGH);

        String created = mockMvc.perform(post("/api/incidents")
                        .with(user("reporter1").roles("REPORTER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();
        String code = objectMapper.readTree(created).get("incidentCode").asText();

        mockMvc.perform(get("/api/incidents").with(user("helpdesk1").roles("HELPDESK"))
                        .param("status", "NEW").param("q", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(patch("/api/incidents/" + id + "/status")
                        .with(user("helpdesk1").roles("HELPDESK"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newStatus\":\"TRIAGE\",\"note\":\"Đã tiếp nhận\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TRIAGE"));
        mockMvc.perform(patch("/api/incidents/" + id + "/assign")
                        .with(user("helpdesk1").roles("HELPDESK"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeUserId\":" + analyst1User.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedToUsername").value("analyst1"))
                .andExpect(jsonPath("$.assignedToFullName").value("Phạm Gia Huy"));
        mockMvc.perform(get("/api/incidents/" + id + "/logs").with(user("manager1").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[2].actionType").value("ASSIGNMENT"))
                .andExpect(jsonPath("$[2].actor").value("helpdesk1"))
                .andExpect(jsonPath("$[2].actorFullName").value("Trần Minh Quân"))
                .andExpect(jsonPath("$[2].newValue").value("analyst1"))
                .andExpect(jsonPath("$[2].newValueFullName").value("Phạm Gia Huy"));

        mockMvc.perform(get("/api/incidents").with(user("analyst1").roles("ANALYST"))
                        .param("mine", "ASSIGNED").param("q", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/incidents").with(user("analyst2").roles("ANALYST"))
                        .param("mine", "ASSIGNED").param("q", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        String beforeEdit = mockMvc.perform(get("/api/incidents/" + id)
                        .with(user("analyst1").roles("ANALYST")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long version = objectMapper.readTree(beforeEdit).get("version").asLong();
        String edit = "{\"title\":\"Đã xác minh đăng nhập bất thường\",\"description\":\"Đã đối chiếu nhật ký truy cập\",\"expectedVersion\":" + version + "}";
        mockMvc.perform(put("/api/incidents/" + id).with(user("reporter1").roles("REPORTER"))
                        .contentType(MediaType.APPLICATION_JSON).content(edit))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/incidents/" + id).with(user("helpdesk1").roles("HELPDESK"))
                        .contentType(MediaType.APPLICATION_JSON).content(edit))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/incidents/" + id).with(user("analyst1").roles("ANALYST"))
                        .contentType(MediaType.APPLICATION_JSON).content(edit))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Đã xác minh đăng nhập bất thường"));
        mockMvc.perform(put("/api/incidents/" + id).with(user("manager1").roles("MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON).content(edit))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/incidents/" + id).with(user("reporter1").roles("REPORTER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Cảnh báo đăng nhập bất thường"))
                .andExpect(jsonPath("$.description").value("Phát hiện nhiều lần đăng nhập thất bại"))
                .andExpect(jsonPath("$.assignedToUsername").doesNotExist());

        mockMvc.perform(patch("/api/incidents/" + id + "/status")
                        .with(user("analyst1").roles("ANALYST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newStatus\":\"INVESTIGATING\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/incidents/" + id + "/triage")
                        .with(user("helpdesk1").roles("HELPDESK"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryId\":" + testCategoryId
                                + ",\"severity\":\"HIGH\",\"note\":\"Đã xác minh phạm vi\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.triagedAt").exists())
                .andExpect(jsonPath("$.tasks").isEmpty());
        mockMvc.perform(patch("/api/incidents/" + id + "/status")
                        .with(user("analyst1").roles("ANALYST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newStatus\":\"INVESTIGATING\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/incidents/" + id).with(user("helpdesk1").roles("HELPDESK")))
                .andExpect(status().isForbidden());
        String triaged = mockMvc.perform(get("/api/incidents/" + id).with(user("analyst1").roles("ANALYST")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        mockMvc.perform(patch("/api/incidents/" + id + "/status")
                        .with(user("analyst1").roles("ANALYST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newStatus\":\"RESOLVED\",\"note\":\"Chưa hoàn tất checklist\"}"))
                .andExpect(status().isBadRequest());
        var tasks = objectMapper.readTree(triaged).get("tasks");
        long waivedId = tasks.get(0).get("id").asLong();
        mockMvc.perform(post("/api/incidents/{id}/tasks/{taskId}/waive", id, waivedId)
                        .with(user("manager1").roles("MANAGER")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Không có dịch vụ cần kiểm tra ở bước này\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.waiverReason").exists());
        for (var task : tasks) {
            if (task.get("id").asLong() == waivedId) continue;
            mockMvc.perform(patch("/api/incidents/{id}/tasks/{taskId}/toggle", id, task.get("id").asLong())
                            .with(user("analyst1").roles("ANALYST")))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(patch("/api/incidents/" + id + "/status")
                        .with(user("analyst1").roles("ANALYST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newStatus\":\"RESOLVED\",\"note\":\"Đã chặn nguồn truy cập\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/incidents").with(user("manager1").roles("MANAGER"))
                        .param("status", "RESOLVED").param("q", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(patch("/api/incidents/" + id + "/status")
                        .with(user("manager1").roles("MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newStatus\":\"CLOSED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Vui lòng chọn loại kết luận trước khi đóng sự cố"));
        mockMvc.perform(patch("/api/incidents/" + id + "/status")
                        .with(user("manager1").roles("MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"newStatus":"CLOSED","resolutionType":"TRUE_POSITIVE","note":"Duyệt hồ sơ",
                             "impactSummary":"Ảnh hưởng một máy chủ","rootCauseAssessment":"Thông tin đăng nhập bị lộ",
                             "followUp":"Kiểm tra các tài khoản tương tự","followUpOwnerUsername":"analyst1",
                             "followUpDueAt":"%s","recoveryNotNeededReason":"Không gián đoạn dịch vụ"}
                            """.formatted(java.time.OffsetDateTime.now().plusDays(7))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
        String followUps = mockMvc.perform(get("/api/incidents/" + id + "/follow-ups")
                        .with(user("analyst1").roles("ANALYST"))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long followUpId = objectMapper.readTree(followUps).get(0).get("id").asLong();
        mockMvc.perform(get("/api/incidents/follow-ups/queue").with(user("manager1").roles("MANAGER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(followUpId));
        mockMvc.perform(get("/api/incidents/follow-ups/queue").with(user("analyst1").roles("ANALYST")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/incidents/{id}/follow-ups/{followUpId}/complete", id, followUpId)
                        .with(user("analyst1").roles("ANALYST")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Đã rà soát và ghi nhận kết quả\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completedAt").exists());

        mockMvc.perform(get("/api/incidents/" + id).with(user("reporter1").roles("REPORTER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
        mockMvc.perform(post("/api/incidents/" + id + "/comments")
                        .with(user("manager1").roles("MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Chỉnh sửa sau khi đóng\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/incidents/" + id + "/status")
                        .with(user("analyst1").roles("ANALYST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newStatus\":\"REOPENED\",\"note\":\"Có dấu hiệu lặp lại\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/incidents/" + id + "/status")
                        .with(user("manager1").roles("MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newStatus\":\"REOPENED\",\"note\":\"Phát hiện dấu hiệu mới\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REOPENED"))
                .andExpect(jsonPath("$.cycleNumber").value(2))
                .andExpect(jsonPath("$.tasks[0].isCompleted").value(false));
        mockMvc.perform(get("/api/incidents/" + id + "/audit-integrity")
                        .with(user("admin-flow").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));
    }

    @Test
    void duplicateIsLinkedAndClosedWithoutInventingTechnicalResolutionTime() throws Exception {
        Incident original = createTestIncident(reporter2User, analyst1User, IncidentStatus.INVESTIGATING);
        Incident duplicate = createTestIncident(reporter1User, null, IncidentStatus.NEW);
        String path = "/api/incidents/" + duplicate.getId();
        mockMvc.perform(patch(path + "/triage").with(user("manager1").roles("MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode().put("categoryId", testCategoryId)
                                .put("severity", "MEDIUM").put("duplicateOfId", original.getId())
                                .put("note", "Cùng sự cố đã được tiếp nhận").toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicateOfId").value(original.getId()));
        mockMvc.perform(patch(path + "/status").with(user("manager1").roles("MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"newStatus":"CLOSED","resolutionType":"DUPLICATE","note":"Đã đối chiếu hồ sơ gốc",
                             "impactSummary":"Theo dõi trong hồ sơ gốc","rootCauseAssessment":"Đánh giá theo hồ sơ gốc"}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolutionType").value("DUPLICATE"))
                .andExpect(jsonPath("$.closedAt").exists())
                .andExpect(jsonPath("$.resolvedAt").doesNotExist());
        mockMvc.perform(get(path).with(user("reporter1").roles("REPORTER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicateOfId").doesNotExist());
    }

    @Test
    void managerCannotApproveOwnHighSeveritySubmission() throws Exception {
        Incident incident = createTestIncident(reporter1User, analyst1User, IncidentStatus.RESOLVED);
        incident.setResolvedBy(managerUser);
        incidentRepository.save(incident);
        mockMvc.perform(patch("/api/incidents/{id}/status", incident.getId()).with(user("manager1").roles("MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                            {"newStatus":"CLOSED","resolutionType":"TRUE_POSITIVE","note":"Tự duyệt",
                             "impactSummary":"Ảnh hưởng nội bộ","rootCauseAssessment":"Đã xác định"}
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ca mức cao cần người duyệt khác người trình duyệt"));
    }

    @Test
    void evidenceIsPreservedAndVisibleOnlyToTechnicalTeam() throws Exception {
        var incident = createTestIncident(reporter1User, analyst1User, IncidentStatus.INVESTIGATING);
        var reporter = user("reporter1").roles("REPORTER");
        var analyst = user("analyst1").roles("ANALYST");
        String path = "/api/incidents/" + incident.getId() + "/attachments";
        byte[] bytes = "Điều tra tài sản".getBytes(StandardCharsets.UTF_8);
        String body = mockMvc.perform(multipart(path).file(
                        new MockMultipartFile("file", "collected.txt", MediaType.TEXT_PLAIN_VALUE, bytes)).with(reporter))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long fileId = objectMapper.readTree(body).get("id").asLong();
        mockMvc.perform(post(path + "/" + fileId + "/evidence").with(analyst)
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.createObjectNode()
                                .put("source", "Nhật ký dịch vụ")
                                .put("collectedAt", java.time.OffsetDateTime.now().minusMinutes(1).toString()).toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sha256").exists())
                .andExpect(jsonPath("$.canRemove").value(false));
        mockMvc.perform(delete(path + "/" + fileId).with(user("manager1").roles("MANAGER")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/attachments/" + fileId + "/download").with(reporter))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/attachments/" + fileId + "/download").with(analyst))
                .andExpect(status().isOk()).andExpect(content().bytes(bytes));
    }

    @Test
    void emergencyDisableSurfacesOpenCasesForHandover() throws Exception {
        User target = getOrCreateUser("analyst-emergency", "analyst-emergency@example.test",
                getOrCreateRole(RoleName.ANALYST), null);
        Incident incident = createTestIncident(reporter1User, target, IncidentStatus.INVESTIGATING);
        var admin = user("admin-flow").roles("ADMIN");
        String path = "/api/admin/users/" + target.getId();
        mockMvc.perform(post(path + "/lock").with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(path + "/emergency-lock").with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Nghi ngờ tài khoản bị chiếm quyền\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false));
        assertEquals(target.getTokenVersion() + 1,
                userRepository.findById(target.getId()).orElseThrow().getTokenVersion());
        mockMvc.perform(get("/api/incidents").param("handover", "true").param("q", incident.getIncidentCode())
                        .with(user("manager1").roles("MANAGER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].needsHandover").value(true));
    }

    @Test
    void escalatesWhileInvestigatingAndRequiresServiceOwnerVerification() throws Exception {
        Incident incident = createTestIncident(reporter1User, analyst1User, IncidentStatus.INVESTIGATING);
        incident.setTriagedAt(com.attt.incident.util.IncidentTime.now());
        incidentRepository.save(incident);
        String path = "/api/incidents/" + incident.getId();
        var manager = user("manager1").roles("MANAGER");
        var analyst = user("analyst1").roles("ANALYST");
        var owner = user("reporter2").roles("REPORTER");
        mockMvc.perform(patch(path + "/severity").with(manager).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"severity":"CRITICAL","note":"Rủi ro lan sang dịch vụ quan trọng",
                             "serviceOwnerUsername":"reporter2"}
                            """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.escalatedAt").exists())
                .andExpect(jsonPath("$.status").value("INVESTIGATING"));
        mockMvc.perform(post(path + "/escalation/acknowledge").with(owner).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Đã tham gia điều phối khôi phục\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.escalationAcknowledgedAt").exists());
        String recovered = "{\"newStatus\":\"RECOVERED\",\"note\":\"Dịch vụ đã ổn định\"}";
        mockMvc.perform(patch(path + "/status").with(analyst).contentType(MediaType.APPLICATION_JSON).content(recovered))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(path + "/recovery/verify").with(owner).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Đã kiểm tra tính toàn vẹn và phục hồi dịch vụ\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.recoveryVerifiedAt").exists());
        mockMvc.perform(patch(path + "/status").with(analyst).contentType(MediaType.APPLICATION_JSON).content(recovered))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RECOVERED"));
    }

    @Test
    void helpdeskOnlySeesIntakeForItsDepartment() throws Exception {
        User helpdesk = getOrCreateUser("helpdesk-finance", "helpdesk-finance@example.test",
                getOrCreateRole(RoleName.HELPDESK), null);
        helpdesk.setDepartment("Tài chính");
        userRepository.save(helpdesk);
        Incident incident = createTestIncident(reporter1User, null, IncidentStatus.NEW);
        incident.setIntakeDepartment("Tài chính");
        incidentRepository.save(incident);
        var authorized = user(helpdesk.getUsername()).roles("HELPDESK");
        var sharedQueue = user("helpdesk1").roles("HELPDESK");
        String path = "/api/incidents/" + incident.getId();
        mockMvc.perform(get(path).with(authorized)).andExpect(status().isOk());
        mockMvc.perform(get(path).with(sharedQueue)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/incidents").param("q", incident.getIncidentCode()).with(sharedQueue))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void sharedIocAcrossIncidentsReturnsCorrelatedIncidentCodes() throws Exception {
        Incident first = createTestIncident(reporter1User, analyst1User, IncidentStatus.INVESTIGATING);
        Incident second = createTestIncident(reporter2User, analyst1User, IncidentStatus.INVESTIGATING);
        Incident restricted = createTestIncident(reporter2User, analyst2User, IncidentStatus.INVESTIGATING);

        mockMvc.perform(post("/api/incidents/" + restricted.getId() + "/iocs")
                        .with(user("analyst2").roles("ANALYST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"IPV4\",\"value\":\"198.51.100.77\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/incidents/" + first.getId() + "/iocs")
                        .with(user("analyst1").roles("ANALYST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"IPV4\",\"value\":\"198[.]51[.]100[.]77\",\"description\":\"C2 beacon\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.value").value("198.51.100.77"))
                .andExpect(jsonPath("$.correlatedIncidentCodes").isEmpty());

        mockMvc.perform(post("/api/incidents/" + second.getId() + "/iocs")
                        .with(user("analyst1").roles("ANALYST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"IPV4\",\"value\":\"198.51.100.77\",\"description\":\"Cùng C2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correlatedIncidentCodes[0]").value(first.getIncidentCode()))
                .andExpect(jsonPath("$.correlatedIncidentCodes.length()").value(1));
        mockMvc.perform(get("/api/incidents/" + second.getId()).with(user("reporter2").roles("REPORTER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.iocs").isEmpty());

        mockMvc.perform(post("/api/incidents/" + second.getId() + "/iocs")
                        .with(user("analyst1").roles("ANALYST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"IPV4\",\"value\":\"999.999.1.1\"}"))
                .andExpect(status().isBadRequest());
    }
}
