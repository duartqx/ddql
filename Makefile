VERSION := 0.0.$$(git rev-list --count HEAD)

fmt:
	@./gradlew spotlessApply -Pversion=$(VERSION)

check:
	@./gradlew spotlessCheck :test :ddql-hibernate:test -Pversion=$(VERSION) --rerun-tasks

build:
	@./gradlew build -Pversion=$(VERSION)

localpub:
	@./gradlew publishToMavenLocal -Pversion=$(VERSION) -Dmaven.repo.local=/tmp/m2

centralpub:
	@./gradlew publishAggregationToCentralPortal -Pversion=$(VERSION)