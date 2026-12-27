# Release guide

## Windows x64 installer

Download [QUEST-1.1.0-windows-x64.exe](https://github.com/muhammadwali0/quest/releases/download/v1.1.0/QUEST-1.1.0-windows-x64.exe)
and its [SHA-256 file](https://github.com/muhammadwali0/quest/releases/download/v1.1.0/QUEST-1.1.0-windows-x64.exe.sha256)
into one directory. In PowerShell, check the download before launching it.

```powershell
$file = 'QUEST-1.1.0-windows-x64.exe'
$expected = (Get-Content "$file.sha256" -Raw).Split(' ')[0]
if ((Get-FileHash $file -Algorithm SHA256).Hash -ne $expected) {
    throw 'Installer checksum mismatch'
}
Start-Process ".\$file" -Wait
```

Open **QUEST** from the Start menu. Setup installs for the current user
under `%LOCALAPPDATA%\QUEST`, including Java 27 and JavaFX. No separate
JDK or Maven installation is needed. Use Windows Settings to uninstall
QUEST. The installer is unsigned. The checksum verifies file integrity
and does not establish publisher identity.

The [Windows workflow](../.github/workflows/windows.yml) runs on Windows
Server 2025 x64. It checks Maven tests and all five JavaFX views, verifies
the JavaFX module archive, converts the project icon and builds the
installer with jpackage and WiX. It installs the generated executable,
compares the installed jar with the tested jar, checks the window title
and the loaded JVM path, then uninstalls QUEST. The tested installer and
checksum are available in the `windows-x64` workflow artifact for seven
days. Consumer desktop editions were not tested separately.

## Linux application image

The tar archive targets Linux x86-64. The bundled Java 27 runtime
removes the need for a separate JDK installation to launch this image.
Use an up-to-date glibc desktop with GTK 3, fonts and X11 or XWayland.
The workflow tests the launcher on Ubuntu. The extracted image is also
checked on Arch Linux. Compatibility with every libc or desktop environment
is unverified. Use the source build when native libraries differ.

Download the tar archive and its SHA-256 file from the same [release](https://github.com/muhammadwali0/quest/releases/latest)
and run the following in a fresh directory.

```sh
sha256sum -c QUEST-1.1.0-linux-x64.tar.gz.sha256
tar -xzf QUEST-1.1.0-linux-x64.tar.gz
./QUEST/bin/QUEST
```

Keep the entire directory together. The image includes runtime notices
under `lib/runtime/legal`. QUEST has no selected software licence.
The checksum detects an incomplete or changed download. The release
archive is unsigned.

## Linux tag workflow

The [Linux release workflow](../.github/workflows/release.yml) rehearses
the build on pull requests that modify its definition or the Maven project
file. It runs on tags matching `v*.*.*` and checks that the tag agrees
with the numeric version of the newly built jar.

1. A read-only job selects Temurin 27, runs Maven verification, checks the
   JavaFX module archive digest, and packages with jpackage.
2. It creates a tarball and checksum, verifies extraction, compares the
   embedded application jar and checks for broken symbolic links. It runs
   DesktopSmoke on Xvfb and launches the extracted binary on a second
   display. The latter check requires the actual QUEST window to appear.
3. For a tag, the job transfers the files through a one-day workflow
   artifact. Only the separate draft job gets repository write permission.
   It verifies the checksum again and uses `gh release create` with `--verify-tag` and `--draft`.
   Pull requests cannot publish a release through this workflow.
4. Download the draft assets to an empty directory. Repeat the checksum
   and launch checks above. Inspect the five views and the demonstration
   on the extracted application. Check the Windows build before publishing
   the draft, as described in the maintainer checklist.

## Manual Linux rebuild and fallback

Install JDK 27 and Maven, check `mvn -v` and set JAVA_HOME to the JDK.
Obtain the [JavaFX 27.0.1 Linux x64 JMOD archive](https://download2.gluonhq.com/openjfx/27.0.1/openjfx-27.0.1_linux-x64_bin-jmods.zip).
The archive used for this release had SHA-256
`323ceb45b938485f6921d7c31c994cc649adb1f75b16192580ff84a3119694ba`.
Unpack it outside the repository and set FX_JMODS to the directory
containing javafx.controls.jmod. From the repository root run

```sh
mvn clean verify
mkdir -p target/input target/image
cp target/quest-1.1.0.jar target/input/
"$JAVA_HOME/bin/jpackage" --type app-image --name QUEST --app-version 1.1.0 \
  --input target/input --dest target/image --main-jar quest-1.1.0.jar \
  --main-class quest.ui.Quest --icon assets/quest.png \
  --module-path "$FX_JMODS:$JAVA_HOME/jmods" --add-modules javafx.controls \
  --java-options '--add-modules=javafx.controls' \
  --java-options '--enable-native-access=javafx.graphics'
tar -C target/image -czf QUEST-1.1.0-linux-x64.tar.gz QUEST
sha256sum QUEST-1.1.0-linux-x64.tar.gz > QUEST-1.1.0-linux-x64.tar.gz.sha256
```

Move the two files to a fresh directory for the extraction check. Runtime
builds, environment and timestamps may affect binary checksums. The build
does not promise byte-for-byte reproducibility.

## Maintainer checklist

1. Update the Maven and interface versions, changelog, technical notes
   and screenshots. Inspect the release pull request and check the
   verification and packaging jobs before merging.
2. On clean, synchronised main run Maven verification and
   [the desktop test](codebase-guide.md#reproduction-and-maintenance).
   Check the push workflow against the same commit. Build and test the
   local image before tagging.
3. Tag the verified commit once. Never move a published release tag.

```sh
git tag -a v1.1.0 -m 'QUEST 1.1.0'
git push origin refs/tags/v1.1.0
gh run list --workflow release.yml --event push
gh run list --workflow windows.yml --event push
```

4. After the Linux workflow succeeds, download the draft assets. Check
   the archive and exercise the packaged application.

```sh
check=$(mktemp -d)
gh release download v1.1.0 --pattern '*-linux-x64.tar.gz*' --dir "$check"
(cd "$check" && sha256sum -c QUEST-1.1.0-linux-x64.tar.gz.sha256 &&
  tar -xzf QUEST-1.1.0-linux-x64.tar.gz && ./QUEST/bin/QUEST)
```

5. Confirm the successful Windows run belongs to the release commit.
   Set `run_id` to the Windows run ID from step 3. For a packaging change after tagging,
   confirm the production inputs match the tag and use the successful
   Windows run for that change. The workflow also supports manual dispatch
   on a branch containing the packaging workflow. Check the desktop
   captures and installer log before uploading the two files.

```sh
revision=$(gh run view "$run_id" --json headSha --jq .headSha)
git diff --exit-code v1.1.0 "$revision" -- pom.xml src/main assets/quest.png
gh run download "$run_id" --name windows-x64 --dir "$check"
(cd "$check" && sha256sum -c QUEST-1.1.0-windows-x64.exe.sha256)
gh release upload v1.1.0 "$check"/QUEST-1.1.0-windows-x64.exe*
```

6. Prepare the notes in a local file. Once the checks pass, publish the
   draft and compare the reported asset digests with the local files.

```sh
gh release edit v1.1.0 --notes-file release-notes.md --draft=false --latest
gh release view v1.1.0 --json url,tagName,assets
```

If the workflow is unavailable, use the tested local archive from the same
tag. In the absence of an existing draft or published release, create a
draft manually and perform the same download and publication checks.

```sh
gh release create v1.1.0 --verify-tag --draft --title 'QUEST 1.1.0' \
  --notes-file release-notes.md QUEST-1.1.0-linux-x64.tar.gz \
  QUEST-1.1.0-linux-x64.tar.gz.sha256
```
