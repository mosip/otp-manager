# Kernel Otp Manager Service

## Overview
This service provides functions to generate and validate OTP.

## Build & run (for developers)
The project requires JDK 21.0.3
and mvn version - 3.9.6.
1. Build and install:
    ```
    $ cd kernel
    $ mvn install -DskipTests=true -Dmaven.javadoc.skip=true -Dgpg.skip=true
    ```
2. Build Docker for a service:
    ```
    $ cd <service folder>
    $ docker build -f Dockerfile
    ```
## Configuration
Application settings for a non-local profile come from the config server
(`application-default.properties` and `kernel-default.properties` for the
released tag). The `local` profile uses `src/main/resources/application-local.properties`.

## Deploy
Helm charts are under `helm/otpmanager`. Container build uses the Dockerfile in this module.

## Test
```
mvn test -Dgpg.skip=true
```

## APIs
API documentation is available [here](https://mosip.github.io/documentation/1.2.0/kernel-otpmanager-service.html).
