# Core Generator CLI smoke fixture

From this directory run:

```sh
gradle generateCoreApiFiles -Pfeature=sample -Pmethod=save
```

The single annotated endpoint is the input. The generated request, domain/data repository and use case are outputs, not hand-maintained sources. The fixture does not call a server. Generated files are ignored. The fixture uses no Koin scopes; a consumer with Koin can enable them through the existing plugin options.
