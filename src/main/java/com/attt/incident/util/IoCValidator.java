package com.attt.incident.util;

import com.attt.incident.entity.IoCType;
import com.attt.incident.exception.BadRequestException;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Chuẩn hóa và kiểm tra định dạng kỹ thuật cho các Indicator of Compromise (IoC).
 * Đảm bảo kho bằng chứng SOC chỉ lưu các artifact đúng chuẩn kỹ thuật, phục vụ
 * việc đối chiếu (correlation) xuyên suốt các sự cố.
 */
public final class IoCValidator {

    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$"
    );
    private static final Pattern DOMAIN_PATTERN = Pattern.compile(
            "^(?=.{1,253}$)([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}$"
    );
    private static final Pattern MD5_PATTERN = Pattern.compile("^[a-f0-9]{32}$");
    private static final Pattern SHA256_PATTERN = Pattern.compile("^[a-f0-9]{64}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9._%+\\-]+@([A-Za-z0-9\\-]+\\.)+[A-Za-z]{2,63}$"
    );

    private IoCValidator() {
    }

    /**
     * Chuẩn hóa giá trị IoC (xử lý defang phổ biến trong SOC như hxxp://, [.], (.)
     * và chuẩn hóa chữ thường cho các loại không phân biệt hoa thường) đồng thời
     * kiểm tra tính hợp lệ theo {@link IoCType}.
     */
    public static String normalizeAndValidate(IoCType type, String rawValue) {
        if (type == null) {
            throw new BadRequestException("Loại IoC không được để trống");
        }
        if (rawValue == null || rawValue.isBlank()) {
            throw new BadRequestException("Giá trị IoC không được để trống");
        }
        String trimmed = rawValue.trim();

        return switch (type) {
            case IPV4 -> validateIpv4(refangDots(trimmed));
            case DOMAIN -> validateDomain(refangDots(trimmed).toLowerCase(Locale.ROOT));
            case URL -> validateUrl(refangUrl(trimmed));
            case MD5_HASH -> validateHash(trimmed.toLowerCase(Locale.ROOT), MD5_PATTERN, "MD5 (32 ký tự hex)");
            case SHA256_HASH -> validateHash(trimmed.toLowerCase(Locale.ROOT), SHA256_PATTERN, "SHA-256 (64 ký tự hex)");
            case EMAIL_ADDRESS -> validateEmail(refangDots(trimmed).toLowerCase(Locale.ROOT));
            case FILE_PATH -> validateFilePath(trimmed);
        };
    }

    private static String refangDots(String value) {
        return value.replace("[.]", ".").replace("(.)", ".");
    }

    private static String refangUrl(String value) {
        String refanged = refangDots(value);
        if (refanged.regionMatches(true, 0, "hxxps://", 0, 8)) {
            refanged = "https://" + refanged.substring(8);
        } else if (refanged.regionMatches(true, 0, "hxxp://", 0, 7)) {
            refanged = "http://" + refanged.substring(7);
        }
        return refanged;
    }

    private static String validateIpv4(String candidate) {
        if (!IPV4_PATTERN.matcher(candidate).matches()) {
            throw new BadRequestException("Địa chỉ IPv4 không hợp lệ (ví dụ hợp lệ: 192.0.2.10)");
        }
        return candidate;
    }

    private static String validateDomain(String candidate) {
        if (IPV4_PATTERN.matcher(candidate).matches() || !DOMAIN_PATTERN.matcher(candidate).matches()) {
            throw new BadRequestException("Tên miền (Domain) không hợp lệ (ví dụ hợp lệ: malicious.example.com)");
        }
        return candidate;
    }

    private static String validateUrl(String candidate) {
        try {
            URI uri = new URI(candidate);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null
                    || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))
                    || host == null || host.isBlank()) {
                throw new BadRequestException("URL phải bắt đầu bằng http:// hoặc https:// và có host hợp lệ");
            }
            return candidate;
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadRequestException("Định dạng URL không hợp lệ");
        }
    }

    private static String validateHash(String candidate, Pattern pattern, String label) {
        if (!pattern.matcher(candidate).matches()) {
            throw new BadRequestException("Giá trị băm không đúng định dạng " + label);
        }
        return candidate;
    }

    private static String validateEmail(String candidate) {
        if (!EMAIL_PATTERN.matcher(candidate).matches()) {
            throw new BadRequestException("Địa chỉ email IoC không hợp lệ");
        }
        return candidate;
    }

    private static String validateFilePath(String candidate) {
        if (candidate.contains("\0") || candidate.contains("\r") || candidate.contains("\n")) {
            throw new BadRequestException("Đường dẫn tệp chứa ký tự điều khiển không hợp lệ");
        }
        boolean looksLikeUnixPath = candidate.startsWith("/") || candidate.startsWith("./") || candidate.startsWith("../");
        boolean looksLikeWindowsPath = candidate.matches("^[A-Za-z]:[\\\\/].+") || candidate.startsWith("\\\\");
        boolean hasSeparator = candidate.contains("/") || candidate.contains("\\");
        if (!looksLikeUnixPath && !looksLikeWindowsPath && !hasSeparator) {
            throw new BadRequestException("Đường dẫn tệp phải chứa dấu phân cách '/' hoặc '\\' (ví dụ: /tmp/dropper.sh hoặc C:\\Windows\\Temp\\a.exe)");
        }
        return candidate;
    }
}
