/**
 * Shape of the RFC 7807 responses produced by ApiExceptionHandler.
 *
 * Field-level validation errors arrive under `invalidFields`, which is the
 * property name the backend sets; there is no `errors` member.
 */
export type ProblemDetails = {
  title?: string;
  detail?: string;
  invalidFields?: Record<string, string>;
};

export async function apiErrorMessage(response: Response): Promise<string> {
  const fallback = `Request failed (${response.status})`;

  try {
    const problem = (await response.json()) as ProblemDetails;
    const fieldErrors = Object.values(problem.invalidFields ?? {}).filter(Boolean);

    if (fieldErrors.length > 0) {
      return fieldErrors.join("; ");
    }

    return problem.detail || problem.title || fallback;
  } catch {
    return fallback;
  }
}
