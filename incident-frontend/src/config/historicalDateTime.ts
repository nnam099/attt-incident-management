import dayjs, { type Dayjs } from 'dayjs';

function valuesAfter(value: number, total: number) {
    return Array.from({ length: total - value - 1 }, (_, index) => value + index + 1);
}

export const historicalDateTimePicker = {
    disabledDate: (date: Dayjs) => date.isAfter(dayjs(), 'day'),
    disabledTime: (date: Dayjs) => {
        const now = dayjs();
        if (!date.isSame(now, 'day')) return {};

        return {
            disabledHours: () => valuesAfter(now.hour(), 24),
            disabledMinutes: (hour: number) => hour === now.hour() ? valuesAfter(now.minute(), 60) : [],
            disabledSeconds: (hour: number, minute: number) => hour === now.hour() && minute === now.minute()
                ? valuesAfter(now.second(), 60) : [],
        };
    },
};

export const validateHistoricalDateTime = (label: string) => ({
    validator: async (_rule: unknown, value?: Dayjs | null) => {
        if (value?.isAfter(dayjs())) throw new Error(`${label} không được ở tương lai`);
    },
});
