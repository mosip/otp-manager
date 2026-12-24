[![Maven Package upon a push](https://github.com/mosip/otp-manager/actions/workflows/push-trigger.yml/badge.svg?branch=release-1.3.x)](https://github.com/mosip/otp-manager/actions/workflows/push-trigger.yml)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=mosip_otp-manager&metric=alert_status)](https://sonarcloud.io/dashboard?branch=release-1.3.x&id=mosip_otp-manager)

# OTP Manager

Generates and validates one-time passwords for MOSIP. The OTP value is never stored in plaintext: the row id is `HMAC-SHA512(key:otp)` and the lookup key is `HMAC-SHA512(key)`.

| | |
|---|---|
| Service | `kernel-otpmanager-service` (version in `kernel/kernel-otpmanager-service/pom.xml`) |
| Port / context | `8085` · `/v1/otpmanager` |
| Stack | JDK 21 · Spring Boot **4.1.1** · Spring Cloud **2025.1.3** · springdoc **3.1.1** |
| MOSIP libs | `kernel-core` and `kernel-auth-adapter` from [mosip/commons](https://github.com/mosip/commons) `release-1.4.x` (no `kernel-bom`) |
| License | MPL-2.0 · Copyright (c) 2018-2026 MOSIP |

Hibernate DAO and the logger facade are inside `kernel-core`. JSON uses Jackson 2.22.3 (`com.fasterxml.jackson`).

## Run locally

From `kernel/kernel-otpmanager-service` (JDK 21 and Maven 3.9 on `PATH`). `kernel-core` and `kernel-auth-adapter` (versions in `pom.xml`, from `mosip/commons` `release-1.4.x`) must already be in the local Maven repository.

Windows:

```bat
run-local.bat init
run-local.bat start
run-local.bat smoke
run-local.bat stop
```

Linux, macOS, Git Bash:

```bash
./run-local.sh init
./run-local.sh start
./run-local.sh smoke
./run-local.sh stop
```

`all` runs init, tests, start, and smoke. `test` runs Maven tests. `docker` packages and runs the image. Optional environment: `PORT`, `SPRING_PROFILES_ACTIVE`, `SPRING_CLOUD_CONFIG_URI`, `SPRING_CLOUD_CONFIG_LABEL`.

| URL | |
|---|---|
| Health | http://127.0.0.1:8085/v1/otpmanager/actuator/health |
| Swagger (Authorize button) | http://127.0.0.1:8085/v1/otpmanager/swagger-ui/index.html |
| OpenAPI | http://127.0.0.1:8085/v1/otpmanager/v3/api-docs |
| Generate | `POST /v1/otpmanager/otp/generate` |
| Validate | `GET /v1/otpmanager/otp/validate?key=&otp=` |

Swagger UI shows **Authorize**. Paste `Bearer <token>` or the raw token the auth adapter expects. The header name is `Authorization`.

The `local` profile accepts OTP `111111` (`local.env.otp`) without a real HMAC check. Logs and the pid file stay under `.local/` (gitignored).

## Build

```bash
cd kernel/kernel-otpmanager-service
mvn clean install -Dgpg.skip=true
```

JaCoCo fails the build below **90%** instruction and line coverage on controllers, services, and `util`. Config, dto, entity, exception, constant, repository, and the Boot application class are excluded. `git-commit-id-plugin` writes `service-git.properties` into the jar.

## Features

- OTP from `SecureRandom`, with configurable length, character set, expiry, freeze time, and max validation attempts.
- Key freeze after repeated failures.
- Auth adapter roles on both endpoints.
- SMS/email is done by other MOSIP services; this service only issues and checks the OTP.

## Pre-requisites

- JDK 21
- Maven 3.9.x
- PostgreSQL 10 or higher for a non-local profile
- Docker, only for the docker command
- Config server when not using the `local` profile

## Database Setup
The OTP Manager service requires a PostgreSQL database.

### Option 1: Using Deployment Script (Recommended)
1. Navigate to the `db_scripts/mosip_otp` directory.
2. Run the `deploy.sh` script.

   ```bash
   cd db_scripts/mosip_otp
   ./deploy.sh
   ```

### Option 2: Manual Setup
1. Create a database
   Log into postgresql and create a database for the OTP Manager service.
   ```sql
   CREATE DATABASE mosip_otp;
   ```
2. Create a schema
   Log into postgresql and create a schema for the OTP Manager service.
   ```sql
   CREATE SCHEMA otp;
   ```
3. Run the SQL scripts provided in the `db_scripts/mosip_otp` directory to create the necessary tables.

## Configurations
The service configuration can be found in `kernel/kernel-otpmanager-service/src/main/resources/application-local.properties`. Key configurations include:

- `mosip.kernel.otp.default-length`: OTP length used when generating (e.g., 6). Must sit between min and max.
- `mosip.kernel.otp.min-length` / `mosip.kernel.otp.max-length`: Allowed OTP length range (default 1 and 9).
- `mosip.kernel.otp.charset`: Characters drawn for each position (default `0123456789`). Do not repeat a character. Validation accepts only this set.
- `mosip.kernel.otp.expiry-time`: Time in seconds before an OTP expires.
- `mosip.kernel.otp.key-freeze-time`: Time in seconds to freeze a key after multiple failed attempts.
- `mosip.kernel.otp.validation-attempt-threshold`: Number of allowed validation attempts before blocking.
- `mosip.kernel.otp.min-key-length`: Minimum length of the key.
- `mosip.kernel.otp.max-key-length`: Maximum length of the key.

## Secure OTP

The code is drawn with `SecureRandom`. Each character is chosen on its own from `mosip.kernel.otp.charset`. The caller key and the clock are not inputs, so knowing a phone number, email, UIN, or the time of the call does not let anyone compute the OTP. Each worker thread keeps its own `SecureRandom` and reuses it.

What is stored is only two hashes:

| Column | Value |
|---|---|
| `ref_id` | `HMAC-SHA512(key)` |
| `id` | `HMAC-SHA512(key:otp)` |

A copy of the table does not contain the OTP. Validate looks up `ref_id`, checks expiry, freeze, and the attempt count, compares `HMAC-SHA512(key:otp)`, and deletes the row on success.

Guessing only works by calling validate. Three controls bound that:

| Control | Default | Effect |
|---|---|---|
| `default-length` + `charset` | 6 digits | 1,000,000 possible values |
| `validation-attempt-threshold` | 3 | The 4th failure freezes the key |
| `expiry-time` | 120 seconds | The code dies when the window ends |
| `key-freeze-time` | 7200 seconds | Frozen key cannot generate or validate |

Six digits and 3 tries is about a 0.0003% chance per issued OTP. That is the usual bar for a code a person types. Raising the length or the alphabet is what makes it harder. A different hash or cipher does not, because the value is already random.

Set min, max, and the generated length to the same number so a shorter guess is rejected. List each character in `charset` once. A repeat makes that character more likely.

**8-digit numeric** (100 million values, still easy to type):

```properties
mosip.kernel.otp.default-length=8
mosip.kernel.otp.min-length=8
mosip.kernel.otp.max-length=8
mosip.kernel.otp.charset=0123456789
mosip.kernel.otp.expiry-time=60
mosip.kernel.otp.validation-attempt-threshold=3
mosip.kernel.otp.key-freeze-time=7200
```

**8-character alphabet** (about 1.1 trillion values). `0`, `O`, `1`, and `I` are left out so the code is easier to read:

```properties
mosip.kernel.otp.default-length=8
mosip.kernel.otp.min-length=8
mosip.kernel.otp.max-length=8
mosip.kernel.otp.charset=23456789ABCDEFGHJKLMNPQRSTUVWXYZ
mosip.kernel.otp.expiry-time=60
mosip.kernel.otp.validation-attempt-threshold=3
mosip.kernel.otp.key-freeze-time=7200
```

The `local` profile accepts `111111` (`local.env.otp`) while `mosip.kernel.auth.proxy-otp` is `true`. Set that property to `false` and restart to validate the code returned by generate. Use that profile only on a workstation.

The `local` profile also skips the authmanager token check (`mosip.global.end-points=/**`). Generate and validate do not need an `Authorization` header. Any other profile still requires a token whose roles match `mosip.role.kernel.postotpgenerate` and `mosip.role.kernel.getotpvalidate`.

## Local Deployment

Before running this service, make sure the config service is running.

1. **Build the Project**
   Navigate to the kernel directory and build the project.
   ```bash
   cd kernel
   mvn clean install -Dgpg.skip=true
   ```

2. **Run the Service**

   `kernel-auth-adapter` is a dependency in `kernel/kernel-otpmanager-service/pom.xml` and is packaged inside the jar. The image does not download it.

   JVM flags for a cluster install are `additionalResources.javaOpts` in `helm/otpmanager/values.yaml`. The chart passes that string as `JDK_JAVA_OPTIONS`.

   ```bash
   cd kernel/kernel-otpmanager-service
   java -Dspring.profiles.active=local -jar target/kernel-otpmanager-service-*.jar
   ```

The config server must be running before a non-local profile starts. `kernel-auth-adapter` is already inside the jar.

## Local Setup using docker image
1. Pull the docker image from the docker hub:
   ```bash
   docker pull mosipid/kernel-otpmanager-service:latest
   ```
2. Run the Docker container:
   ```bash
   docker run -d --name otpmanager-service \
     -p 8085:8085 \
     -e active_profile_env=local \
     mosipid/kernel-otpmanager-service:latest
   ```

## Local Setup by building docker image
1. **Build the Docker image**
   Navigate to the service directory and build the image.
   ```bash
   cd kernel/kernel-otpmanager-service
   docker build -t mosip/kernel-otpmanager-service .
   ```
2. **Run the Docker container**
   ```bash
   docker run -d --name otpmanager-service \
     -p 8085:8085 \
     -e active_profile_env=local \
     mosip/kernel-otpmanager-service:latest
   ```

## Deployment
Scripts for deployment are available in the `deploy` directory.

## Upgrade
Upgrade scripts for the database are available in the `db_upgrade_scripts` directory.

## Documentation

### API Documentation
API endpoints, base URL (kernel-otpmanager-service), and mock server details are available via Stoplight and Swagger documentation: [API Documentation](https://mosip.github.io/documentation/1.2.0/kernel-otpmanager-service.html)

### Product Documentation
To know more about OTP Manager in the perspective of functional and use cases you can refer to our main document: [OTP Manager Documentation](https://docs.mosip.io/1.1.5/modules/kernel/common-services-functionality)

## Contribution & Community
We welcome contributions from everyone!

[Check here](https://docs.mosip.io/1.2.0/community/code-contributions) to learn how you can contribute code to this application.

If you have any questions or run into issues while trying out the application, feel free to post them in the [MOSIP Community](https://community.mosip.io/) — we’ll be happy to help you out.

[GitHub Issues](https://github.com/mosip/otp-manager/issues)

![License: MPL 2.0](https://img.shields.io/badge/License-MPL_2.0-brightgreen.svg)
