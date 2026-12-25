# Books API

A small Spring Boot REST API for keeping a reading list, used to demonstrate an automated software delivery process. The application is simple on purpose: the focus of the project is the pipeline around it.

Course project for *Modern DevOps Practices*, FMI, Sofia University.

## Technologies used

### Application

| Technology | Used for |
|---|---|
| Java 25 | Programming language |
| Spring Boot 4.1 | Application framework |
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
| GitHub Actions | Running the CI pipeline |
| Docker | Packaging the application as an image |
| Kubernetes | Running and updating the application |
| minikube | Local Kubernetes cluster |
| kind | Temporary Kubernetes cluster in the pipeline |
| SonarQube Cloud | Static code analysis (SAST) and quality gate |
| JaCoCo | Measuring test coverage |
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

The Dockerfile uses a multi-stage build: the first stage compiles the application with the JDK, and the final image contains only the JRE and the application. It runs as a non-root user.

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

## Tests

```bash
./mvnw clean test
```

| Test class | What it checks |
|---|---|
| `BookServiceTest` | Business logic: creating, finding, marking as read, filtering and deleting books |
| `BookControllerTest` | Endpoints, HTTP status codes and JSON responses, using MockMvc without starting a server |
| `VersionControllerTest` | The version endpoint returns the configured version |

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
| Require status checks to pass | A pull request can be merged only when the `test` check is green |
| Block force pushes | The history of `main` cannot be rewritten |
| Restrict deletions | `main` cannot be deleted |
| Require status checks to pass | A pull request can be merged only when `test`, `docker` and `deploy` are green |

No approvals are required, because the project has a single developer and GitHub does not allow approving your own pull request.

## CI/CD pipeline

Defined in [`.github/workflows/pipeline.yml`](.github/workflows/pipeline.yml). It runs on every pull request to `main` and again after each merge.

| Job | Purpose |
|---|---|
| `test` | Compiles the project and runs all tests |
| `sonar` | Analyses the code and fails if the quality gate is not met |
| `docker` | Builds the Docker image, only if the analysis passes |
| `deploy` | Deploys to a temporary kind cluster and runs a smoke test |

The workflow has read-only access to the repository (`contents: read`), following the principle of least privilege.
The smoke test checks the health endpoint, the books endpoint and that `/api/version` returns the current commit.
