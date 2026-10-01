import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import App from "./App";

const okJson = (body: unknown) =>
  Promise.resolve(
    new Response(JSON.stringify(body), {
      status: 200,
      headers: { "content-type": "application/json" }
    })
  );

/**
 * App issues three requests on mount, in this order: /api/hello, /api/status
 * and /api/widgets. The mocks below are queued in that order.
 */
function stubInitialLoad() {
  vi.stubGlobal(
    "fetch",
    vi
      .fn()
      .mockImplementationOnce(() =>
        okJson({
          message: "Hello world",
          service: "psi-sandbox",
          status: "ok",
          version: "0.1.0"
        })
      )
      .mockImplementationOnce(() => okJson({ status: "UP", database: "UP" }))
      .mockImplementationOnce(() => okJson([]))
  );
}

describe("App", () => {
  beforeEach(stubInitialLoad);

  afterEach(() => {
    cleanup();
    vi.unstubAllGlobals();
  });

  it("shows API, application, and database status", async () => {
    render(<App />);

    expect(await screen.findByText("Hello world")).toBeInTheDocument();
    expect(screen.getByText("0.1.0")).toBeInTheDocument();
    // Application status and database status both report UP.
    expect(screen.getAllByText("UP")).toHaveLength(2);
  });

  it("reports DOWN when the status endpoint says the database is unreachable", async () => {
    vi.stubGlobal(
      "fetch",
      vi
        .fn()
        .mockImplementationOnce(() =>
          okJson({ message: "Hello world", service: "psi-sandbox", status: "ok", version: "0.1.0" })
        )
        .mockImplementationOnce(() => okJson({ status: "DEGRADED", database: "DOWN" }))
        .mockImplementationOnce(() => okJson([]))
    );

    render(<App />);

    expect(await screen.findByText("DOWN")).toBeInTheDocument();
  });

  it("shows a field-level Problem Details message instead of raw JSON", async () => {
    render(<App />);
    await screen.findByText("Hello world");

    // The body mirrors ApiExceptionHandler, which publishes field errors under
    // `invalidFields`. A fixture using any other property name would pass while
    // the real endpoint still showed only the generic detail text.
    vi.mocked(fetch).mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          title: "Request validation failed",
          detail: "One or more request fields are invalid.",
          invalidFields: { name: "name is required" }
        }),
        {
          status: 400,
          headers: { "content-type": "application/problem+json" }
        }
      )
    );

    fireEvent.change(screen.getByLabelText("Widget name"), { target: { value: "x" } });
    fireEvent.click(screen.getByRole("button", { name: "Create" }));

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent("name is required");
    });
    expect(screen.getByRole("alert")).not.toHaveTextContent("{");
  });

  it("clears the field and reloads the list after a successful create", async () => {
    render(<App />);
    await screen.findByText("Hello world");

    const created = { id: 1, name: "Walking Skeleton Widget", createdAt: new Date().toISOString() };

    vi.mocked(fetch)
      .mockImplementationOnce(() => okJson(created))
      // The component refreshes all three resources after a create.
      .mockImplementationOnce(() =>
        okJson({ message: "Hello world", service: "psi-sandbox", status: "ok", version: "0.1.0" })
      )
      .mockImplementationOnce(() => okJson({ status: "UP", database: "UP" }))
      .mockImplementationOnce(() => okJson([created]));

    const input = screen.getByLabelText("Widget name") as HTMLInputElement;
    fireEvent.change(input, { target: { value: "Walking Skeleton Widget" } });
    fireEvent.click(screen.getByRole("button", { name: "Create" }));

    expect(await screen.findByText("Walking Skeleton Widget")).toBeInTheDocument();
    await waitFor(() => expect(input.value).toBe(""));
  });
});
