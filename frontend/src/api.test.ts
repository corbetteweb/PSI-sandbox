import { describe, expect, it } from "vitest";
import { apiErrorMessage } from "./api";

describe("apiErrorMessage", () => {
  it("surfaces field-level Problem Details validation errors", async () => {
    const response = new Response(
      JSON.stringify({
        title: "Request validation failed",
        errors: { name: "name is required" }
      }),
      {
        status: 400,
        headers: { "Content-Type": "application/problem+json" }
      }
    );

    await expect(apiErrorMessage(response)).resolves.toBe("name is required");
  });

  it("falls back to the HTTP status when the body is not JSON", async () => {
    const response = new Response("bad gateway", { status: 502 });

    await expect(apiErrorMessage(response)).resolves.toBe("Request failed (502)");
  });
});
