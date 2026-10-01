export type ProblemDetails = {
  title?: string;
  detail?: string;
  errors?: Record<string, string>;
};

export async function apiErrorMessage(response: Response): Promise<string> {
  const fallback = `Request failed (${response.status})`;

  try {
    const problem = (await response.json()) as ProblemDetails;
    const fieldErrors = Object.values(problem.errors ?? {}).filter(Boolean);

    if (fieldErrors.length > 0) {
      return fieldErrors.join("; ");
    }

    return problem.detail || problem.title || fallback;
  } catch {
    return fallback;
  }
}
