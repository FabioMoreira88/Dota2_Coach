import { afterEach, describe, expect, it } from "vitest";
import { capturarOrigem, lerOrigem, normalizarOrigem } from "./origem";

afterEach(() => window.localStorage.clear());

describe("origem", () => {
  it("guarda o primeiro link e ignora os seguintes", () => {
    capturarOrigem("?ref=Twitch-Fulano", 1000);
    capturarOrigem("?utm_source=reddit", 2000);
    expect(lerOrigem(3000)).toBe("twitch-fulano");
  });

  it("aceita utm_source, recusa códigos estranhos e expira em 60 dias", () => {
    capturarOrigem("?ref=<script>", 1000);
    expect(lerOrigem(1000)).toBeUndefined();
    capturarOrigem("?utm_source=reddit", 1000);
    expect(lerOrigem(1000)).toBe("reddit");
    expect(lerOrigem(1000 + 61 * 24 * 60 * 60 * 1000)).toBeUndefined();
    expect(normalizarOrigem("a".repeat(41))).toBeNull();
  });
});
