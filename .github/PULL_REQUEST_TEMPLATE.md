## Summary
Briefly describe what this pull request changes and why.

## Type of Change
- [ ] Bug fix
- [ ] New feature
- [ ] Refactor / Architecture improvement
- [ ] Documentation / CI

## Engineering Checklist
- [ ] All UI strings are defined in both `values/strings.xml` and `values-en/strings.xml` (no hardcoded text).
- [ ] Any Room schema change includes an explicit non-destructive `Migration` and exported schema JSON.
- [ ] Backup payload changes remain backward-compatible with older JSON backups.
- [ ] Unit tests added/updated and `./gradlew testDebugUnitTest assembleDebug --no-daemon` passes cleanly.
