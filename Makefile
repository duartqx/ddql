VERSION := 0.0.$$(git rev-list --count HEAD)

fmt:
	@./gradlew spotlessApply -Pversion=$(VERSION)

check:
	@./gradlew spotlessCheck :test e2e -Pversion=$(VERSION) --rerun-tasks

e2e:
	@./gradlew e2e -Pversion=$(VERSION) --rerun-tasks

build:
	@./gradlew build -Pversion=$(VERSION)

localpub:
	@./gradlew publishToMavenLocal -Pversion=$(VERSION) -Dmaven.repo.local=/tmp/m2

centralpub:
	@set -e; \
	CENTRAL_PORTAL_USERNAME="$$(pass show maven/central/username)"; \
	CENTRAL_PORTAL_PASSWORD="$$(pass show maven/central/password)"; \
	GPG_SIGNING_KEY="$$(pass show maven/gpg-signing-key)"; \
	GPG_SIGNING_PASSWORD="$$(pass show maven/gpg-passphrase)"; \
	export CENTRAL_PORTAL_USERNAME CENTRAL_PORTAL_PASSWORD GPG_SIGNING_KEY GPG_SIGNING_PASSWORD; \
	./gradlew publishAggregationToCentralPortal -Pversion=$(VERSION)