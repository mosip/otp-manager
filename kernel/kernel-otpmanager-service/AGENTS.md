# kernel-otpmanager-service/

```
OtpmanagerBootApplication          @Profile("!test")
├── controller/
│   ├── OtpGeneratorController     POST /otp/generate
│   └── OtpValidatorController     GET /otp/validate
├── service/impl/
│   ├── OtpGeneratorServiceImpl
│   └── OtpValidatorServiceImpl    expiry · freeze · attempts · delete on success
├── util/                          OtpProvider SecureRandom · charset/min/max from config · OtpManagerUtils
├── repository/                    OtpRepository
├── entity/                        OtpEntity
└── config/                        SwaggerConfig Authorize · ReqResFilter
```

pom: `kernel-core` · `kernel-auth-adapter` 1.4.1-SNAPSHOT · `spring-boot-jackson2` · no `kernel-bom` · ZIP
run: `mvn clean install "-Dgpg.skip=true"` · `run-local.bat|sh` `init|start|smoke|stop|test|all|docker`
local: `:8085` `/v1/otpmanager` · OTP `111111` · health `/v1/otpmanager/actuator/health` · swagger `/v1/otpmanager/swagger-ui/index.html`
do not change `run-local.sh` `IMAGE` or `CONTEXT`
