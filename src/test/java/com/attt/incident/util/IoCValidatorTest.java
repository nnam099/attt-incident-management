package com.attt.incident.util;

import com.attt.incident.entity.IoCType;
import com.attt.incident.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IoCValidatorTest {

    @Test
    void normalizesAndValidatesIpv4IncludingDefanged() {
        assertEquals("192.168.1.10", IoCValidator.normalizeAndValidate(IoCType.IPV4, " 192[.]168[.]1[.]10 "));
        assertThrows(BadRequestException.class,
                () -> IoCValidator.normalizeAndValidate(IoCType.IPV4, "999.1.1.1"));
    }

    @Test
    void normalizesAndValidatesDomain() {
        assertEquals("c2.bad-domain.example.com",
                IoCValidator.normalizeAndValidate(IoCType.DOMAIN, "C2[.]Bad-Domain.Example.COM"));
        assertThrows(BadRequestException.class,
                () -> IoCValidator.normalizeAndValidate(IoCType.DOMAIN, "192.168.1.1"));
        assertThrows(BadRequestException.class,
                () -> IoCValidator.normalizeAndValidate(IoCType.DOMAIN, "not_a_domain"));
    }

    @Test
    void normalizesAndValidatesUrlIncludingHxxpDefang() {
        assertEquals("https://evil.example.com/dropper.bin",
                IoCValidator.normalizeAndValidate(IoCType.URL, "hxxps://evil[.]example[.]com/dropper.bin"));
        assertThrows(BadRequestException.class,
                () -> IoCValidator.normalizeAndValidate(IoCType.URL, "ftp://evil.example.com/file"));
    }

    @Test
    void validatesMd5AndSha256Hashes() {
        assertEquals("d41d8cd98f00b204e9800998ecf8427e",
                IoCValidator.normalizeAndValidate(IoCType.MD5_HASH, "D41D8CD98F00B204E9800998ECF8427E"));
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                IoCValidator.normalizeAndValidate(IoCType.SHA256_HASH,
                        "E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855"));
        assertThrows(BadRequestException.class,
                () -> IoCValidator.normalizeAndValidate(IoCType.MD5_HASH, "not-a-valid-md5"));
        assertThrows(BadRequestException.class,
                () -> IoCValidator.normalizeAndValidate(IoCType.SHA256_HASH, "d41d8cd98f00b204e9800998ecf8427e"));
    }

    @Test
    void validatesEmailAndFilePath() {
        assertEquals("phishing@evil.example.org",
                IoCValidator.normalizeAndValidate(IoCType.EMAIL_ADDRESS, "Phishing@Evil[.]Example.org"));
        assertEquals("/tmp/payload.elf",
                IoCValidator.normalizeAndValidate(IoCType.FILE_PATH, "/tmp/payload.elf"));
        assertEquals("C:\\Windows\\Temp\\loader.dll",
                IoCValidator.normalizeAndValidate(IoCType.FILE_PATH, "C:\\Windows\\Temp\\loader.dll"));
        assertThrows(BadRequestException.class,
                () -> IoCValidator.normalizeAndValidate(IoCType.FILE_PATH, "justfilename.exe"));
    }
}
