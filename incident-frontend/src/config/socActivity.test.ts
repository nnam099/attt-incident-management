import { describe, expect, it } from 'vitest';
import { buildActivitySeries } from './socActivity';

describe('SOC activity chart', () => {
    it('includes empty days and both boundary dates in the SOC time zone', () => {
        const points = buildActivitySeries({ '2026-11-27': 4, '2026-12-04': 5 }, 'week',
            new Date('2026-12-03T23:50:00Z'));
        expect(points).toHaveLength(8);
        expect(points[0]).toMatchObject({ bucket: '2026-11-27', count: 4 });
        expect(points[1].count).toBe(0);
        expect(points.at(-1)).toMatchObject({ bucket: '2026-12-04', count: 5 });
    });

    it('groups the yearly range by calendar month without dropping the boundary month', () => {
        const points = buildActivitySeries({ '2026-07-02': 2, '2026-07-15': 3, '2025-12-01': 20 }, 'year',
            new Date('2026-12-04T03:00:00Z'));
        expect(points.find(point => point.bucket === '2026-07')?.count).toBe(5);
        expect(points[0]).toMatchObject({ bucket: '2025-12', count: 0 });
        expect(points.at(-1)?.bucket).toBe('2026-12');
    });
});
