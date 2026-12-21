# helm/otpmanager/

```
.
├── Chart.yaml
├── values.yaml
└── templates/   deployment service virtualservice servicemonitor extra-list service-account
```

image `kernel-otpmanager-service` · `:8085` · health `/v1/otpmanager/actuator/health`
edit `values.yaml` + templates · no `run-local`
