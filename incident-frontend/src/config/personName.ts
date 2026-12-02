export function personName(fullName?: string | null, username?: string | null, fallback = '—') {
    return fullName?.normalize('NFC').trim().replace(/\s+/g, ' ') || username?.trim() || fallback;
}
