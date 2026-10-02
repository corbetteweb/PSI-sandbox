# AI-assisted walking-skeleton retrospective

## Context

The PSI sandbox was built as a deliberately small end-to-end learning slice. AI assistance was used to accelerate repository scaffolding, Java/Spring implementation, CI troubleshooting, documentation, observability, and the Azure deployment design. The goal was not to outsource engineering judgment; it was to shorten feedback loops while keeping every artifact inspectable in GitHub and every acceptance criterion explicit.

## What worked well

AI was most effective when the desired outcome was concrete and verifiable: make the Maven wrapper reproducible, fix a CI permission failure, expose a health endpoint, add persistence, update tests, or translate an acceptance criterion into a repository change. GitHub Actions provided an objective check after each change, which prevented conversational confidence from being treated as proof. Keeping the repository intentionally small also made AI-generated changes easier to review.

The strongest pattern was: define one vertical requirement, implement it, run CI, inspect the result, then update the project record. That produced a traceable progression from Hello World to validation, JPA persistence, metrics, Docker, React, and Azure-ready deployment.

## Where AI needed correction

AI can over-complete a technical task while missing the assignment-level definition of done. The backend became more capable than the original skeleton required, while front-end URL, remote deployment, branch CD, persistent cloud SQL, and the retrospective itself were still incomplete. The correction was to compare the repository against the PSPC-4 acceptance criteria rather than against the amount of code already written.

AI-generated infrastructure also requires human validation against the real PSI Azure subscription, naming rules, security policies, cost controls, and identity model. Repository code can make the deployment reproducible, but it cannot prove cloud access that has not been granted.

## Engineering decisions retained

- One repository and one container package the React UI and Spring Boot API together.
- H2 remains the zero-configuration local/test database.
- The Azure profile uses Azure SQL Database (free offer) so the remote environment proves persistent SQL at no cost.
- Azure Container Apps is the remote runtime because it keeps the deployment surface small.
- GitHub Actions remains the source of CI/CD truth.
- Every branch produces its own Container App while sharing the sandbox Azure SQL database.
- Application, error and access logs go to the console in Azure and flow to Log Analytics; local rolling application/access log files remain available for manual QA.


## Lessons from the Azure deployment

Provisioning the real sandbox showed most clearly where AI is strong and where it guesses confidently.

- **Platform constraints only surfaced by trying.** The subscription turned out to be a Free Trial in a tenant that blocks app registrations. PostgreSQL was restricted or out of capacity in every allowed region, and Azure SQL was restricted in `eastus`. The AI's first fix, moving Postgres to another region, failed twice before querying the subscription's offer type exposed the real cause. The durable fix was switching to the Azure SQL free offer, and GitHub OIDC moved to a federated user-assigned managed identity instead of an app registration.
- **Plausible but wrong details.** The AI registered OIDC subjects in the documented `repo:owner/name` form; this repository actually issues the immutable-ID form (`owner@id/name@id`), so the first deploy failed at login. It also wrote T-SQL that passed `QUOTENAME(...)` directly to `EXEC`, which SQL Server rejects. Both were caught only by running against the real system, not by review.
- **Pipeline subtleties.** `workflow_run` always executes the default branch's copy of the deploy workflow, so a branch that changes the workflow cannot deploy itself automatically until merged.
- **Remote evidence differs from local evidence.** Access logs written to files satisfied the requirement locally but never reached Log Analytics, because container files are ephemeral. Checking the live logs, not the configuration, revealed the gap.

The common thread: AI was fast at producing and correcting infrastructure, but every assumption about the environment needed an observable check (a CLI query, a failing run, a live log) before it could be trusted.

## Remaining

The Free Trial subscription must be upgraded to pay-as-you-go before day 30 to keep the free services running; the spending limit stays on.
