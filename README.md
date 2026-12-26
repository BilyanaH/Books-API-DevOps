# Books API

A small Spring Boot REST API for keeping a reading list, used to demonstrate an automated software delivery process. The application is simple on purpose: the focus of the project is the pipeline around it.

Course project for *Modern DevOps Practices*, FMI, Sofia University.

## Solution overview

```mermaid
flowchart LR
    A[Issue] --> B[Feature branch] --> C[Pull request]
    C --> D[Tests]
    D --> E[SonarQube Cloud]
    E --> F[Docker build]
    F --> G[Trivy scan]
    G -->|after merge to main| H[Push to GHCR]
    H --> I[Deploy to Kubernetes]
    I --> J[Smoke test]
```

If any check fails, the following steps do not run and the pull request cannot be merged.

## Technologies used

### Application

| Technology | Used for |
|---|---|
| Java 25 | Programming language |
| Spring Boot 4.2 | Application framework |
| Spring Web | REST endpoints and JSON conversion |
| Spring Boot Actuator | Health check endpoint |
| springdoc-openapi | Swagger UI for exploring and trying the API |

### Build and testing

| Technology | Used for |
|---|---|
| Maven Wrapper | Building with the same Maven version on every machine |
| JUnit | Running the tests |
| MockMvc | Testing the endpoints without starting a server |

### DevOps

| Technology | Used for |
|---|---|
| Git | Version control and feature branches |
| GitHub Issues and pull requests | Planning and reviewing changes |
| GitHub Rulesets | Protecting the `main` branch |
| GitHub Actions | Running the CI/CD pipeline |
| SonarQube Cloud | Static code analysis (SAST) and quality gate |
| JaCoCo | Measuring test coverage |
| Docker | Packaging the application as an image |
| Trivy | Scanning the Docker image for known vulnerabilities |
| GitHub Container Registry | Storing the scanned images |
| Kubernetes | Running and updating the application |
| kind | Temporary Kubernetes cluster in the pipeline |
| minikube | Running Kubernetes locally for development and the demo |

## API

| Method | Endpoint | Description | Success | Errors |
|---|---|---|---|---|
| GET | `/api/books` | List all books | 200 | |
| GET | `/api/books/{id}` | Get one book | 200 | 404 |
| GET | `/api/books/unread` | List unread books | 200 | |
| POST | `/api/books` | Add a book | 201 | 400 if the title is blank |
| PUT | `/api/books/{id}/read` | Mark a book as read | 200 | 404 |
| DELETE | `/api/books/{id}` | Delete a book | 204 | 404 |
| GET | `/api/version` | Show the running version | 200 | |
| GET | `/actuator/health` | Health check | 200 | |

Example request body for `POST /api/books`:

```json
{ "title": "Pod igoto", "author": "Ivan Vazov" }
```

Example response:

```json
{ "id": 3, "title": "Pod igoto", "author": "Ivan Vazov", "read": false }
```

Books are stored in memory, so they are reset to two sample books on every restart.

## Project structure

```
src/main/java/com/devops/books/
├── controller/   REST endpoints
├── service/      business logic and in-memory storage
├── model/        the Book record
├── dto/          request bodies
└── exception/    errors mapped to HTTP status codes
 
k8s/              Kubernetes manifests
.github/workflows CI/CD pipeline
Dockerfile        image definition
```

## Running locally

Requires JDK 25. Maven does not need to be installed.

```bash
git clone https://github.com/BilyanaH/Books-API-DevOps.git
cd Books-API-DevOps
./mvnw spring-boot:run
```

On Windows PowerShell, use `.\mvnw.cmd` instead of `./mvnw`.

- API: http://localhost:8080/api/books
- Swagger UI: http://localhost:8080/swagger-ui/index.html

## Docker

```bash
docker build -t books-api:local .
docker run --rm -p 8080:8080 books-api:local
```

The Dockerfile uses a multi-stage build: the first stage compiles the application with the JDK, and the final image contains only the JRE and the application. It is based on Alpine Linux to keep the image small and reduce the number of packages that can have vulnerabilities. The application runs as a non-root user.

## Kubernetes

The manifests are in the `k8s` folder:

| File | Purpose |
|---|---|
| `deployment.yml` | Runs 2 replicas with rolling updates, health probes and resource limits |
| `service.yml` | Gives the application a stable address inside the cluster |

To run it locally with minikube:

```bash
docker build -t books-api:local .
minikube start
minikube image load books-api:local
kubectl apply -f k8s/
kubectl rollout status deployment/books-api
kubectl port-forward service/books-api 8080:80
```

During an update, a new pod must be ready before an old one is stopped, so the application stays available. Each replica keeps its own books in memory, so the lists can differ between pods.

To see a rolling update, open the application, change the version and follow the rollout:

```bash
minikube service books-api
```

In a second terminal:

```bash
kubectl set env deployment/books-api APP_VERSION=v2
kubectl rollout status deployment/books-api
```

The new version is then visible at `/api/version`.

## Tests

```bash
./mvnw clean test
```

| Test class | What it checks |
|---|---|
| `BookServiceTest` | Business logic: creating, finding, marking as read, filtering and deleting books |
| `BookControllerTest` | Endpoints, HTTP status codes and JSON responses, using MockMvc without starting a server |
| `VersionControllerTest` | The version endpoint returns the configured version |

Test coverage is measured with JaCoCo. After `./mvnw clean verify`, the report is in `target/site/jacoco/index.html`.

The controller tests use the real `BookService` instead of a mock, because it is fast and has no external dependencies.

## Development workflow

The project follows the **feature branch workflow**:

1. Open an issue that describes the change.
2. Create a branch from `main`, for example `feature/tests`.
3. Commit using [Conventional Commits](https://www.conventionalcommits.org), for example `test(books): add service tests`.
4. Open a pull request that closes the issue.
5. Merge once the pipeline is green.

This strategy was chosen because the project is small and `main` should always contain working code. Git Flow would add long-lived branches that are not needed here.

## Branch protection

The `main` branch is protected by a GitHub ruleset that applies to everyone, including the repository owner.

| Rule | Effect |
|---|---|
| Require a pull request before merging | Nobody can push directly to `main` |
| Require status checks to pass | A pull request can be merged only when `test`, `sonar` and `docker` are green |
| Block force pushes | The history of `main` cannot be rewritten |
| Restrict deletions | `main` cannot be deleted |

No approvals are required, because the project has a single developer and GitHub does not allow approving your own pull request.

## CI/CD pipeline

Defined in [`.github/workflows/pipeline.yml`](.github/workflows/pipeline.yml). Each job starts only if the previous one succeeds:

```
test -> sonar -> docker -> deploy
```

| Job | Purpose |
|---|---|
| `test` | Compiles the project and runs all tests |
| `sonar` | Analyses the code and fails if the quality gate is not met |
| `docker` | Builds the image, scans it with Trivy and pushes it to GHCR |
| `deploy` | Deploys the scanned image to a temporary kind cluster and runs a smoke test |

Not every step runs in a pull request:

| Step | Pull request | After merge to `main` |
|---|---|---|
| Tests and SonarQube analysis | Yes | Yes |
| Image build and Trivy scan | Yes | Yes |
| Push to GHCR | No | Yes |
| Deploy to Kubernetes | No | Yes |

The image is built once per run and tagged with the commit SHA, so the image deployed to Kubernetes is exactly the one that was scanned. The smoke test checks the health endpoint, the books endpoint and that `/api/version` returns the current commit.

## Security

| Check | What it covers | When it fails |
|---|---|---|
| SonarQube Cloud (SAST) | The source code of this project | The quality gate is not met |
| Trivy | The base image and third-party libraries | A HIGH or CRITICAL vulnerability has a fix available |

- The SonarQube token is stored in GitHub Secrets and never in the code.
- Each job gets only the permissions it needs. For example, only `docker` can push images.
- The Trivy action is pinned to a commit hash, because version tags can be changed.

## Deep dive: SAST

Two open pull requests show how static analysis protects `main`. They are for demonstration only and are not meant to be merged.

| Pull request | Code | Result |
|---|---|---|
| [#16](https://github.com/BilyanaH/Books-API-DevOps/pull/16) | Reads a file using a name from the request, without checking it | SonarQube blocks the merge |
| [#17](https://github.com/BilyanaH/Books-API-DevOps/pull/17) | Accepts only names from a fixed list | All checks pass |

The vulnerability is a **path traversal**: a request with `../pom.xml` as the name reads a file outside the intended folder. SonarQube finds it with taint analysis, which follows user input from where it enters the application (source) to where it can do harm (sink).

The unit tests pass in both cases, which shows that passing tests do not mean that the code is secure.

## Future improvements

- Store the books in PostgreSQL and manage schema changes with Flyway
- Add an automatic code style check
- Test the running application for vulnerabilities (DAST)
- Deploy to a permanent cluster in the cloud, described with Terraform
- Add monitoring and alerts