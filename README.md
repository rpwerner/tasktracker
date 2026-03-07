# TaskTracker

A serverless personal reminder system built on AWS. You POST a reminder, and TaskTracker emails you the day before and on the day itself — automatically.

Built as a hands-on AWS project to demonstrate real serverless architecture: API Gateway, Lambda, DynamoDB, EventBridge Scheduler, and SNS wired together with deliberate design decisions at every layer.

---

## Architecture

```
POST /reminders
    → API Gateway (Regional endpoint, prod stage)
    → CreateReminderHandler (Lambda)
    → DynamoDB (tasktracker-reminders)

EventBridge Scheduler (cron: 0 7 * * ? *)
    → SendReminderHandler (Lambda)
    → DynamoDB GSI query (by status + date)
    → SNS topic → email notification
    → DynamoDB status update
```

Two Lambdas, one table, one topic. No servers.

---

## How It Works

### Creating a reminder

Send a POST request with a title and date:

```bash
curl -X POST https://<api-id>.execute-api.eu-west-2.amazonaws.com/prod/reminders \
  -H "Content-Type: application/json" \
  -d '{"title": "Dentist at 9am", "reminderDate": "2026-03-15"}'
```

The `CreateReminderHandler` validates the request, generates a UUID, and persists the reminder to DynamoDB with status `CREATED`.

### Sending reminders

Every morning at 7am, EventBridge triggers the `SendReminderHandler`. It runs two queries against a DynamoDB GSI:

- **Tomorrow's reminders** — items with `reminderStatus = CREATED` and `reminderDate = tomorrow` → sends email, updates status to `REMINDED`
- **Today's reminders** — items with `reminderStatus = REMINDED` and `reminderDate = today` → sends email, updates status to `NOTIFIED`

Each reminder passes through a one-way state machine: `CREATED → REMINDED → NOTIFIED`. The status is the query key, so items naturally age out of future queries once processed.

---

## Project Structure

```
tasktracker/
├── src/main/java/com/tasktracker/
│   ├── config/
│   │   ├── AwsClients.java         # Static DynamoDB + SNS clients (container reuse)
│   │   └── Environment.java        # Environment variable bindings
│   ├── handler/
│   │   ├── CreateReminderHandler.java   # POST /reminders → DynamoDB
│   │   ├── SendReminderHandler.java     # Scheduled → query → SNS → update
│   │   ├── HandlerUtil.java             # APIGateway response builder
│   │   └── request/
│   │       └── ReminderRequest.java     # Inbound JSON record
│   ├── model/
│   │   ├── Reminder.java           # Core domain record
│   │   └── ReminderStatus.java     # CREATED | REMINDED | NOTIFIED
│   ├── persistence/
│   │   └── ReminderPersistence.java  # DynamoDB read/write
│   └── service/
│       └── SNSService.java           # SNS email formatting + publish
└── terraform/
    ├── main.tf           # Provider and locals
    ├── variables.tf      # Input variables
    ├── dynamodb.tf       # Table and GSI
    ├── sns.tf            # Topic and email subscription
    ├── iam.tf            # Lambda and scheduler roles
    ├── lambda.tf         # Both Lambdas and CloudWatch log groups
    ├── api_gateway.tf    # REST API, POST /reminders, prod stage
    ├── eventbridge.tf    # Daily 7am scheduler
    └── outputs.tf        # API endpoint, ARNs
```

---

## AWS Infrastructure

All infrastructure is managed by Terraform. The table below is a reference — do not create these resources manually.

| Resource | Name / Detail |
|---|---|
| DynamoDB table | `tasktracker-reminders` — partition key: `id` (String), on-demand billing |
| DynamoDB GSI | `reminderStatus-reminderDate-index` — partition: `reminderStatus`, sort: `reminderDate` |
| Lambda | `tasktracker-create-reminder` — handler: `com.tasktracker.handler.CreateReminderHandler::handleRequest` |
| Lambda | `tasktracker-send-reminder` — handler: `com.tasktracker.handler.SendReminderHandler::handleRequest` |
| API Gateway | `tasktracker-api` — Regional, POST /reminders, Lambda proxy integration, stage: `prod` |
| EventBridge Scheduler | `tasktracker-daily-reminder` — cron `0 7 * * ? *`, timezone: `Europe/London` |
| SNS topic | `tasktracker-alerts` — email subscription |
| IAM roles | `tasktracker-lambda-role`, `tasktracker-scheduler-role` |
| CloudWatch | Log groups for both Lambdas, 14-day retention |
| Region | `eu-west-2` (London) |

### Environment Variables

Managed by Terraform. Shown here for reference only.

Both Lambdas:
```
DYNAMODB_TABLE_NAME=tasktracker-reminders
GSI_NAME=reminderStatus-reminderDate-index
```

`tasktracker-send-reminder` only:
```
SNS_TOPIC_ARN=arn:aws:sns:eu-west-2:<account-id>:tasktracker-alerts
```

---

## Build & Deploy

**Prerequisites:** Java 21+, Maven, Terraform CLI, AWS CLI configured

### First-time setup

```bash
# 1. Build the fat JAR
mvn clean package

# 2. Create terraform/terraform.tfvars with your email
echo 'sns_email = "you@example.com"' > terraform/terraform.tfvars

# 3. Initialise Terraform (downloads the AWS provider — once only)
cd terraform
terraform init

# 4. Preview what will be created
terraform plan

# 5. Create all infrastructure
terraform apply
```

Terraform will output the live API endpoint when complete:

```
api_endpoint = "https://<api-id>.execute-api.eu-west-2.amazonaws.com/prod/reminders"
```

> After apply, AWS sends a subscription confirmation email to your SNS address. Click the link in that email or notifications will not be delivered.

### Subsequent deploys

After any code change, rebuild the JAR and apply. Terraform detects the new JAR via `source_code_hash` and redeploys only the Lambdas:

```bash
mvn clean package && cd terraform && terraform apply
```

### Teardown

To destroy all infrastructure:

```bash
cd terraform
terraform destroy
```

---

## Design Decisions

**UUID generated in the application, not the database.** DynamoDB has no auto-increment. Generating UUIDs in the application layer keeps the domain object complete before it touches persistence, avoids a database round-trip for the ID, and produces unguessable identifiers by default.

**`LocalDate` for `reminderDate`, not `LocalDateTime`.** A reminder is bound to a day, not a moment. Using `LocalDate` makes the intent explicit in the type system and eliminates timezone ambiguity in the query logic.

**GSI on `reminderStatus` + `reminderDate`.** The core access pattern is "give me all items with a specific status on a specific date." Without a GSI this would require a full table scan. The GSI makes this query efficient and direct — access pattern drives index design.

**Static AWS clients in Lambda.** `DynamoDbClient` and `SnsClient` are initialised once as static fields in `AwsClients`. Lambda reuses the container across warm invocations, so static clients avoid re-establishing SDK connections on every request. This is the correct Lambda pattern, not a shortcut.

**Individual `UpdateItem` calls, not batch updates.** DynamoDB's `BatchWriteItem` only supports `PutItem` and `DeleteItem` — there is no batch update operation. The loop is intentional. At higher scale this would become `CompletableFuture`-based parallel updates, but for this volume the loop is honest and readable.

**`reminderStatus` not `status` as the attribute name.** `STATUS` is a reserved word in DynamoDB's expression syntax. Using `reminderStatus` avoids the need for expression attribute name substitution on every query.

**One EventBridge Scheduler, not two.** A single 7am trigger invokes `SendReminderHandler`, which handles both tomorrow's and today's reminders in sequence. Two schedulers would split logic that belongs together and double the infrastructure for no gain.

**Infrastructure as code with Terraform.** All AWS resources are defined in `terraform/`. This makes the infrastructure reproducible, version-controlled, and deployable with a single command. Environment variables are injected by Terraform at apply time — no manual console configuration.

**Email via SNS.** Email delivers the same value with zero friction. SMS is the natural next step for a production version.

---

## Tech Stack

- Java 21
- AWS SDK v2 (DynamoDB, SNS)
- AWS Lambda (Java runtime)
- Jackson (JSON + `JavaTimeModule` for `LocalDate` / `LocalDateTime`)
- JUnit Jupiter 5 (test scope)
- Maven + `maven-shade-plugin` (fat JAR packaging)
- Terraform (infrastructure provisioning)