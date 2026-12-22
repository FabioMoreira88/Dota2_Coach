import { describe, expect, it } from "vitest";
import { type AiUsage, aiUsageNote } from "./jobs";

const PRO: AiUsage = {
  plan: "PRO",
  planName: "Pro",
  dailyLimit: 5,
  usedToday: 1,
  diagnosisMonthlyLimit: 1,
  diagnosesThisMonth: 1,
  diagnosisRemaining: 0,
  commentMonthlyLimit: 4,
  commentsThisMonth: 1,
  commentRemaining: 3,
};

describe("aiUsageNote", () => {
  it("na primeira semana do Pro explica o limite menor", () => {
    const usage = { ...PRO, firstWeekUntil: "2026-12-29T12:00:00Z" };
    expect(aiUsageNote(usage, "diagnosis")).toBe("(limite da primeira semana)");
    expect(aiUsageNote(usage, "comment")).toBe("(usa 1 dos 3 que restam)");
  });

  it("fora da primeira semana fala do limite do mês", () => {
    expect(aiUsageNote(PRO, "diagnosis")).toBe("(limite do plano Pro neste mês)");
  });
});
