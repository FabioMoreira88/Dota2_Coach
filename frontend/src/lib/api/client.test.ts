import { describe, expect, it } from "vitest";
import { csrfMiddleware, csrfToken } from "./client";

describe("csrfToken", () => {
  it("lê o token do cookie do Spring", () => {
    expect(csrfToken("SESSION=abc; XSRF-TOKEN=a%2Bb; outro=1")).toBe("a+b");
    expect(csrfToken("SESSION=abc")).toBeNull();
  });
});

describe("csrfMiddleware", () => {
  const run = (method: string) => {
    document.cookie = "XSRF-TOKEN=tok";
    const request = new Request("http://localhost/api/v1/me/posicao", { method });
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    return (csrfMiddleware.onRequest as any)({ request }) as Request;
  };

  it("manda o token só em chamadas que mudam algo", () => {
    expect(run("PUT").headers.get("X-XSRF-TOKEN")).toBe("tok");
    expect(run("GET").headers.get("X-XSRF-TOKEN")).toBeNull();
  });
});
