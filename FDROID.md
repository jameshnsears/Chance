# F-Droid build — local repro & diagnosis

## 0. Clean the environment

Between runs (container is `--rm`, only build outputs/caches persist in the clone):

```bash
rm -rf /home/jsears/tmp/chance-clean/app/build /home/jsears/tmp/chance-clean/build \
       /home/jsears/tmp/chance-clean/.gradle /home/jsears/tmp/chance-clean/build-logic/build
docker container prune -f
```

Full reset (also drops the server image — next run re-pulls it, ~minutes):

```bash
rm -rf /home/jsears/tmp/chance-clean
docker rmi registry.gitlab.com/fdroid/fdroidserver:buildserver-trixie
```

## 1. Prepare a clean clone (recipe = fdroiddata metadata entry)

```bash
git clone <repo> /home/jsears/tmp/chance-clean
cd /home/jsears/tmp/chance-clean
rm bin/codecov
sed -i -e '/gms/d;/firebase/d' build.gradle.kts   # recipe seds ../build.gradle.kts from app/ — root only, never app/
sed -i -e '/foojay/d' settings.gradle.kts          # no-op today, kept for recipe parity
```

Do NOT sed `app/build.gradle.kts` — deleting `firebase` lines there leaves a dangling
`extensions.configure<CrashlyticsExtension>` block that won't configure.

## 2. Build in the server image

```bash
docker run --rm -it --user vagrant -e HOME=/home/vagrant -e ANDROID_HOME=/opt/android-sdk \
  -v /home/jsears/tmp/chance-clean:/home/vagrant/build/com.github.jameshnsears.chance \
  -w /home/vagrant/build/com.github.jameshnsears.chance/app \
  registry.gitlab.com/fdroid/fdroidserver:buildserver-trixie \
  bash -lc 'gradle assembleFdroidRelease'
```

- Image = production/CI image: JDK 21, SDK `/opt/android-sdk`, `daemon=false`, toolchain auto-download off.
- `gradle` (not `./gradlew`) = `gradlew-fdroid`: fdroidserver deletes the wrapper and runs this.
- Output: `app/build/outputs/apk/fdroid/release/app-fdroid-release-unsigned.apk`
- Not reproduced: fdroidserver scanning/signing, `local.properties` sdk.dir write, recipe NDK install.

### Tell success from failure

1. **Exit code (authoritative)** — `docker run` propagates Gradle's exit code; run immediately after: `echo "exit=$?"` (`0` = success). If piping through `tee`, use `${PIPESTATUS[0]}`.
2. **Log verdict** — success ends `BUILD SUCCESSFUL`; failure ends `FAILURE: Build failed…` + `* What went wrong:` (read that block first). Save the log by dropping `-t` and piping `2>&1 | tee /home/jsears/tmp/fdroid-build.log`, then `grep -A5 "What went wrong" fdroid-build.log`.
3. **Fresh artifact** — `ls -l --time-style=full-iso …/app/build/outputs/apk/fdroid/release/` must show `app-fdroid-release-unsigned.apk` timestamped during this run (stale APK = failed build; §0 cleans it). Sanity: `unzip -l <apk> | grep -E "classes.*dex|AndroidManifest"`.

## 3. Inspect the environment (what's actually installed)

```bash
docker run --rm --user vagrant -e ANDROID_HOME=/opt/android-sdk \
  registry.gitlab.com/fdroid/fdroidserver:buildserver-trixie \
  bash -lc 'java -version; ls $ANDROID_HOME/platforms $ANDROID_HOME/build-tools; gradle --version'
```

## 4. Diagnose by failure

| Symptom in log | Cause | Check / fix |
|---|---|---|
| `Failed to find target with hash string 'android-37.2'` | Server lacks minor platform `android-37.2` (local SDK masks this — you have 37.0 + 37.2) | §3 above; fix = drop `compileSdkMinor` or sdkmanager `platforms;android-37.2` in recipe prebuild |
| `google-services.json is missing` / plugin apply errors | Plugin applied without JSON on clean checkout | Only apply google plugins conditionally when JSON exists (done at HEAD); never apply unconditionally |
| `No matching toolchains found` / auto-download disabled | `gradle-daemon-jvm.properties` (foojay JDK 21) vs server JDK | §3 `java -version`; fix = remove daemon-jvm file in recipe, or accept matching JDK |
| `No hash for gradle version X` | Gradle version not in F-Droid transparency log | Check https://gitlab.com/fdroid/gradle-transparency-log checksums.json |
| OOM / killed | `-Xmx3072m` + parallel on small VM | Retry with `--max-workers=2 -Dorg.gradle.jvmargs=-Xmx2048m` to isolate |
| Scanner flags `bin/codecov` binary | Recipe `rm:` missing | Keep `rm bin/codecov` in recipe |
