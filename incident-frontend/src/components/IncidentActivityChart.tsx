import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { buildActivitySeries } from '../config/socActivity';
import type { TimeFrame } from '../config/socActivity';

export default function IncidentActivityChart({ counts, period, updatedAt }: {
    counts: Record<string, number>;
    period: TimeFrame;
    updatedAt: Date;
}) {
    const series = buildActivitySeries(counts, period, updatedAt);
    const hasActivity = series.some(point => point.count > 0);
    if (!hasActivity) return <div className="workspace-panel-message dashboard-chart-empty">Chưa có hồ sơ trong kỳ này.</div>;

    return <div className="dashboard-chart">
        <ResponsiveContainer width="100%" height="100%" minWidth={0}>
            <BarChart data={series} margin={{ top: 12, right: 9, bottom: 2, left: 0 }} accessibilityLayer>
                <CartesianGrid vertical={false} stroke="var(--line)" strokeDasharray="3 4" />
                <XAxis dataKey="bucket" tickFormatter={(bucket: string) =>
                    series.find(point => point.bucket === bucket)?.label ?? bucket}
                    tick={{ fill: 'var(--muted)', fontSize: 11 }} tickLine={false} axisLine={false}
                    tickMargin={10} minTickGap={period === 'week' ? 10 : 22} interval="preserveStartEnd" />
                <YAxis allowDecimals={false} width={28} tickLine={false} axisLine={false}
                    tick={{ fill: 'var(--muted)', fontSize: 11 }} />
                <Tooltip cursor={{ fill: 'var(--selected)' }} labelFormatter={bucket =>
                    series.find(point => point.bucket === bucket)?.fullLabel ?? bucket}
                    contentStyle={{ background: 'var(--surface)', borderColor: 'var(--line)',
                        borderRadius: 10, color: 'var(--ink)', boxShadow: 'var(--panel-shadow)' }}
                    itemStyle={{ color: 'var(--accent)' }} />
                <Bar dataKey="count" name="Hồ sơ" fill="var(--chart-bar)" radius={[4, 4, 0, 0]}
                    maxBarSize={36} isAnimationActive={false} />
            </BarChart>
        </ResponsiveContainer>
    </div>;
}
