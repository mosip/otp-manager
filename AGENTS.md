# otp-manager

OTP generate/validate · JDK21 · Boot 4.1.1

```
.
├── kernel/kernel-otpmanager-service/   Java
├── .github/           CI
├── helm/              chart
├── deploy/            cluster
├── db_scripts/        schema otp
├── db_upgrade_scripts/  1.2.0.x → 1.3.0 → 1.4.0-B1
├── licenses/          Apache-2.0 · EPL-2.0 · PostgreSQL
└── doc/               Postman collection + local environment
```

`cd kernel/kernel-otpmanager-service && mvn clean install "-Dgpg.skip=true"`
`run-local.bat|sh` `init|start|smoke|stop|test|all|docker` · `:8085` `/v1/otpmanager` · local OTP `111111`

work: 1 folder → that `AGENTS.md` → Grep/Glob → short read → answer
no: subagents · walks · README LICENSE NOTICE THIRD-PARTY* target/ .local logs

freeze: OTP from `SecureRandom` (not HMAC of key+time) · HMAC-SHA512(key) `ref_id` · HMAC-SHA512(key:otp) `id` · no plaintext OTP · `spring-boot-jackson2` · Jackson 2.22.3 only · no `kernel-bom` · JaCoCo ≥90% · Copyright 2018-2026 MOSIP · MPL-2.0 · do not change `run-local.sh` `IMAGE` or `CONTEXT`
