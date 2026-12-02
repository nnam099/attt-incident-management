export type TimeFrame = 'week' | 'month' | 'year';

export const periodOptions: { value: TimeFrame; label: string }[] = [
    { value: 'week', label: '7 ngày' },
    { value: 'month', label: '30 ngày' },
    { value: 'year', label: '365 ngày' },
];

const lookbackDays: Record<TimeFrame, number> = { week: 7, month: 30, year: 365 };
const businessDate = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Ho_Chi_Minh' });

export function buildActivitySeries(counts: Record<string, number>, period: TimeFrame, end = new Date()) {
    const endDate = new Date(`${businessDate.format(end)}T00:00:00Z`);
    const startDate = new Date(endDate);
    startDate.setUTCDate(startDate.getUTCDate() - lookbackDays[period]);
    const series = new Map<string, { bucket: string; label: string; fullLabel: string; count: number }>();
    for (const day = startDate; day <= endDate; day.setUTCDate(day.getUTCDate() + 1)) {
        const iso = day.toISOString().slice(0, 10);
        const [year, month, date] = iso.split('-');
        const grouped = period === 'year';
        const bucket = grouped ? iso.slice(0, 7) : iso;
        const current = series.get(bucket);
        if (current) {
            current.count += counts[iso] ?? 0;
        } else {
            series.set(bucket, {
                bucket,
                label: grouped ? `T${Number(month)}` : `${date}/${month}`,
                fullLabel: grouped ? `Tháng ${Number(month)}/${year}` : `${date}/${month}/${year}`,
                count: counts[iso] ?? 0,
            });
        }
    }
    return Array.from(series.values());
}
