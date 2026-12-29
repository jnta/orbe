SHELL := /usr/bin/env bash
.DEFAULT_GOAL := check

.PHONY: check check-backend check-frontend integration build e2e gate-pr mutation openapi clean

check: check-backend check-frontend

check-backend:
	cd backend && ./gradlew check --console=plain

check-frontend:
	cd frontend && npm run check

integration:
	cd backend && ./gradlew integrationTest --console=plain

build:
	cd backend && ./gradlew bootJar --console=plain
	cd frontend && npm run build

e2e: build
	cd frontend && ORBE_E2E_SKIP_BUILD=1 npm run e2e

gate-pr: check integration e2e

mutation:
	cd backend && ./gradlew mutationTest --console=plain

openapi:
	./scripts/export-openapi.sh
	cd frontend && npm run api:generate

clean:
	cd backend && ./gradlew clean --console=plain
	rm -rf frontend/dist frontend/coverage frontend/test-results frontend/playwright-report
