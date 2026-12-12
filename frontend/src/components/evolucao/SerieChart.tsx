"use client";

import { CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";

export type Serie = { key: string; name: string; color: string };
export type Ponto = { label: string } & Record<string, number | string | null | undefined>;

/**
 * Uma medida ao longo do tempo, com um só eixo. Várias séries só quando são da mesma unidade (mortes por fase);
 * com mais de uma série aparece a legenda.
 */
export function SerieChart({
  data,
  series,
  format,
  domain,
  height = 220,
}: {
  data: Ponto[];
  series: Serie[];
  format: (v: number) => string;
  domain?: [number | "auto", number | "auto"];
  height?: number;
}) {
  return (
    <div style={{ height }} className="w-full text-xs">
      <ResponsiveContainer width="100%" height="100%">
        <LineChart data={data} margin={{ top: 8, right: 16, bottom: 0, left: 0 }}>
          <CartesianGrid stroke="var(--border)" strokeDasharray="0" vertical={false} />
          <XAxis
            dataKey="label"
            stroke="var(--muted)"
            tick={{ fill: "var(--muted)" }}
            tickLine={false}
            axisLine={{ stroke: "var(--border)" }}
          />
          <YAxis
            domain={domain ?? ["auto", "auto"]}
            tickFormatter={format}
            stroke="var(--muted)"
            tick={{ fill: "var(--muted)" }}
            tickLine={false}
            axisLine={false}
            width={48}
          />
          <Tooltip
            formatter={(value) => (typeof value === "number" ? format(value) : "—")}
            contentStyle={{
              background: "var(--card)",
              border: "1px solid var(--border)",
              borderRadius: 6,
              color: "var(--foreground)",
            }}
            labelStyle={{ color: "var(--muted)" }}
            itemStyle={{ color: "var(--foreground)" }}
            cursor={{ stroke: "var(--muted)", strokeWidth: 1 }}
          />
          {series.length > 1 && (
            <Legend
              iconType="plainline"
              wrapperStyle={{ color: "var(--foreground)" }}
              formatter={(name) => <span style={{ color: "var(--foreground)" }}>{name}</span>}
            />
          )}
          {series.map((s) => (
            <Line
              key={s.key}
              type="linear"
              dataKey={s.key}
              name={s.name}
              stroke={s.color}
              strokeWidth={2}
              dot={{ r: 4, fill: s.color, stroke: "var(--card)", strokeWidth: 2 }}
              activeDot={{ r: 5, stroke: "var(--card)", strokeWidth: 2 }}
              connectNulls
              isAnimationActive={false}
            />
          ))}
        </LineChart>
      </ResponsiveContainer>
    </div>
  );
}
