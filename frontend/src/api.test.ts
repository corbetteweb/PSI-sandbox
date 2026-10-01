import { describe, expect, it } from "vitest";
import { apiErrorMessage } from "./api";

/**
 * The bodies below mirror what ApiExceptionHandler actually produces. Field
 * errors are published under `invalidFields`; a fixture using any other
 * property name would pass while the real endpoint stayed broken.
 */
describe("apiErrorMessage", () => {
  it("surfaces field-level Problem Details validation errors", async () => {
    const response = problemResponse(400, {
      type: "about:blank",
      title: "Request validation failed",
      status: 400,
      detail: "One or more request fields are invalid.",
      invalidFields: { name: "name is required" }
    });

    await expect(apiErrorMessage(response)).resolves.toBe("name is required");
  });

  it("joins multiple field errors", async () => {
    const response = problemResponse(400, {
      title: "Request validation failed",
      detail: "One or more request fields are invalid.",
      invalidFields: {
        name: "name is required",
        size: "size must be 120 characters or fewer"
      }
    });

    await expect(apiErrorMessage(response)).resolves.toBe(
      "name is required; size must be 120 characters or fewer"
    );
  });

  it("falls back to detail when no field errors are present", async () => {
    const response = problemResponse(500, {
      title: "Internal Server Error",
      detail: "Something went wrong."
    });

    await expect(apiErrorMessage(response)).resolves.toBe("Something went wrong.");
  });

  it("falls back to the HTTP status when the body is not JSON", async () => {
    const response = new Response("bad gateway", { status: 502 });

    await expect(apiErrorMessage(response)).resolves.toBe("Request failed (502)");
  });
});

function problemResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/problem+json" }
  });
}
