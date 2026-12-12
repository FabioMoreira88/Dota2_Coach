import { describe, expect, it } from "vitest";
import { formatMetric } from "./labels";

describe("formatMetric", () => {
  it("formata como o relatório", () => {
    expect(formatMetric(0.523, "WIN_RATE")).toBe("52,3%");
    expect(formatMetric(125, "SECONDS_DEAD")).toBe("2:05");
    expect(formatMetric(512.36, "GOLD_PER_MIN")).toBe("512,4");
    expect(formatMetric(undefined, "KDA")).toBe("—");
  });
});
