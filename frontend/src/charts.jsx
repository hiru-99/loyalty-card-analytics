import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { money, shortMoney } from './format.js';

const axis = { fontSize: 12, fill: 'var(--muted)' };

function MoneyTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="chart-tip">
      <div className="chart-tip-label">{payload[0].payload.tipLabel ?? label}</div>
      <div>{money(payload[0].value)}</div>
    </div>
  );
}

/** Vertical bars over time / categories (e.g. monthly spend). */
export function ColumnChart({ data, xKey, yKey, height = 220 }) {
  return (
    <ResponsiveContainer width="100%" height={height}>
      <BarChart data={data} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
        <CartesianGrid vertical={false} stroke="var(--grid)" />
        <XAxis dataKey={xKey} tick={axis} tickLine={false} axisLine={{ stroke: 'var(--grid)' }} />
        <YAxis tick={axis} tickLine={false} axisLine={false} tickFormatter={shortMoney} width={64} />
        <Tooltip content={<MoneyTooltip />} cursor={{ fill: 'var(--hover)' }} />
        <Bar dataKey={yKey} fill="var(--accent)" radius={[4, 4, 0, 0]} maxBarSize={36} />
      </BarChart>
    </ResponsiveContainer>
  );
}

/** Horizontal ranked bars (e.g. spend by brand). */
export function RankChart({ data, labelKey, valueKey }) {
  const height = Math.max(120, data.length * 34 + 16);
  return (
    <ResponsiveContainer width="100%" height={height}>
      <BarChart data={data} layout="vertical" margin={{ top: 0, right: 16, left: 0, bottom: 0 }}>
        <CartesianGrid horizontal={false} stroke="var(--grid)" />
        <XAxis type="number" tick={axis} tickLine={false} axisLine={false} tickFormatter={shortMoney} />
        <YAxis type="category" dataKey={labelKey} tick={axis} tickLine={false} axisLine={false} width={130} />
        <Tooltip content={<MoneyTooltip />} cursor={{ fill: 'var(--hover)' }} />
        <Bar dataKey={valueKey} fill="var(--accent)" radius={[0, 4, 4, 0]} barSize={18} />
      </BarChart>
    </ResponsiveContainer>
  );
}
