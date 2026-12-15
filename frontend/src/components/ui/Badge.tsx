import type { ReactNode } from "react";

const TONES = {
  good: "border-good text-good",
  bad: "border-bad text-bad",
  neutral: "border-border text-muted",
  gold: "border-gold text-gold",
} as const;

export function Badge({ tone = "neutral", children }: { tone?: keyof typeof TONES; children: ReactNode }) {
  return <span className={`inline-block rounded-full border px-2 py-0.5 text-xs ${TONES[tone]}`}>{children}</span>;
}
