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
- The Azure profile uses PostgreSQL so the remote environment proves persistent SQL.
- Azure Container Apps is the remote runtime because it keeps the deployment surface small.
- GitHub Actions remains the source of CI/CD truth.
- Every branch can produce its own Container App while sharing the sandbox PostgreSQL database.
- Console logs flow naturally to Azure Log Analytics; local rolling application/access logs remain available for manual QA.

## Next validation

The remaining human/environment step is to provision the Azure sandbox, configure GitHub OIDC credentials and the PostgreSQL administrator secret, then verify a branch deployment from browser → API → database → health endpoint. The final demo should capture the deployed URL, a created widget surviving an application restart/revision, the DB health component reporting UP, and the corresponding GitHub Actions run.
