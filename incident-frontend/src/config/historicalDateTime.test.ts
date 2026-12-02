import dayjs from 'dayjs';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { historicalDateTimePicker, validateHistoricalDateTime } from './historicalDateTime';

describe('historical date and time fields', () => {
    beforeEach(() => {
        vi.useFakeTimers();
        vi.setSystemTime(new Date(2026, 11, 2, 10, 15, 20));
    });
    afterEach(() => vi.useRealTimers());

    it('disables later dates while keeping today and historical dates available', () => {
        const { disabledDate, disabledTime } = historicalDateTimePicker;
        const yesterday = dayjs('2026-12-01T23:59:59');
        expect(disabledDate(yesterday)).toBe(false);
        expect(disabledTime(yesterday)).toEqual({});
        expect(disabledDate(dayjs('2026-12-02T23:59:59'))).toBe(false);
        expect(disabledDate(dayjs('2026-12-03T00:00:00'))).toBe(true);
    });

    it('disables only future time choices on the current date', () => {
        const time = historicalDateTimePicker.disabledTime(dayjs('2026-12-02'));
        expect(time.disabledHours?.()[0]).toBe(11);
        expect(time.disabledMinutes?.(9)).toEqual([]);
        expect(time.disabledMinutes?.(10)[0]).toBe(16);
        expect(time.disabledSeconds?.(10, 14)).toEqual([]);
        expect(time.disabledSeconds?.(10, 15)[0]).toBe(21);
    });

    it('allows empty or current values and rejects a future value on submission', async () => {
        const { validator } = validateHistoricalDateTime('Thời gian phát hiện');
        await expect(validator(undefined, null)).resolves.toBeUndefined();
        await expect(validator(undefined, dayjs())).resolves.toBeUndefined();
        await expect(validator(undefined, dayjs().add(1, 'second')))
            .rejects.toThrow('Thời gian phát hiện không được ở tương lai');
    });
});
