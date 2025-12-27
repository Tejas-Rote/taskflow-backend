# Create Kafka topics for TaskFlow

Write-Host "Creating Kafka topics..." -ForegroundColor Green

# Topic 1: task.dispatch (scheduler sends tasks to workers)
docker exec taskflow-kafka kafka-topics --create `
  --bootstrap-server localhost:9092 `
  --topic taskflow.task.dispatch `
  --partitions 3 `
  --replication-factor 1 `
  --if-not-exists

# Topic 2: task.completed (workers send results back)
docker exec taskflow-kafka kafka-topics --create `
  --bootstrap-server localhost:9092 `
  --topic taskflow.task.completed `
  --partitions 3 `
  --replication-factor 1 `
  --if-not-exists

# Topic 3: job.events (monitoring and audit logs)
docker exec taskflow-kafka kafka-topics --create `
  --bootstrap-server localhost:9092 `
  --topic taskflow.job.events `
  --partitions 1 `
  --replication-factor 1 `
  --if-not-exists

# Topic 4: dlq (dead letter queue for failed tasks)
docker exec taskflow-kafka kafka-topics --create `
  --bootstrap-server localhost:9092 `
  --topic taskflow.dlq `
  --partitions 1 `
  --replication-factor 1 `
  --if-not-exists

Write-Host "`nTopics created successfully!" -ForegroundColor Green

# List all topics
Write-Host "`nListing all topics:" -ForegroundColor Yellow
docker exec taskflow-kafka kafka-topics --list --bootstrap-server localhost:9092
