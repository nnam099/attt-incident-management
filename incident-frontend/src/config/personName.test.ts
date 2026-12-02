import { expect, it } from 'vitest';
import { personName } from './personName';

it('prefers a normalized full name for display', () => {
    expect(personName('  Nguyễn   Thu Trang  ', 'manager_test')).toBe('Nguyễn Thu Trang');
});

it('falls back to the account or an empty-state label when a full name is missing', () => {
    expect(personName('  ', 'analyst01')).toBe('analyst01');
    expect(personName(null, null, 'Chưa phân công')).toBe('Chưa phân công');
});
