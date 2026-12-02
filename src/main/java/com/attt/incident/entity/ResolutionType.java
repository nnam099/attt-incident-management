package com.attt.incident.entity;

/**
 * Loại kết luận sự cố (True/False Positive).
 */
public enum ResolutionType {
    TRUE_POSITIVE,      // Sự cố thực sự
    FALSE_POSITIVE,     // Báo động giả
    BENIGN,             // Hành vi bình thường bị nhận diện nhầm
    NOT_APPLICABLE,     // Ngoài phạm vi SOC
    DUPLICATE           // Đã được theo dõi trong hồ sơ khác
}
