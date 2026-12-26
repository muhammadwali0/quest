# Release guide

## Linux application image

The release archive targets Linux x86-64. The bundled Java 27 runtime
removes the need for a separate JDK installation to launch this image.
Use an up-to-date glibc desktop with GTK 3, fonts and X11 or XWayland.
The verified platform is Arch Linux. Other distributions can use the
source build if their system libraries differ.

Download both files from the same [release](https://github.com/muhammadwali0/quest/releases/latest)
and run the following in a fresh directory.

```sh
sha256sum -c QUEST-1.0.0-linux-x64.tar.gz.sha256
tar -xzf QUEST-1.0.0-linux-x64.tar.gz
./QUEST/bin/QUEST
```

Keep the entire directory together. The image includes runtime notices
under `lib/runtime/legal`. QUEST has no selected software licence.
The checksum detects an incomplete or changed download. The release
archive is unsigned.

## Rebuild the image

Install JDK 27 and Maven, check `mvn -v` and set JAVA_HOME to the JDK.
Obtain the [JavaFX 27.0.1 Linux x64 JMOD archive](https://download2.gluonhq.com/openjfx/27.0.1/openjfx-27.0.1_linux-x64_bin-jmods.zip).
The archive used for this release had SHA-256
`323ceb45b938485f6921d7c31c994cc649adb1f75b16192580ff84a3119694ba`.
Unpack it outside the repository and set FX_JMODS to the directory
containing javafx.controls.jmod. From the repository root run

```sh
mvn clean verify
mkdir -p target/input target/image
cp target/quest-1.0.0.jar target/input/
"$JAVA_HOME/bin/jpackage" --type app-image --name QUEST --app-version 1.0.0 \
  --input target/input --dest target/image --main-jar quest-1.0.0.jar \
  --main-class quest.ui.Quest --icon assets/quest.png \
  --module-path "$FX_JMODS:$JAVA_HOME/jmods" --add-modules javafx.controls \
  --java-options '--add-modules=javafx.controls' \
  --java-options '--enable-native-access=javafx.graphics'
tar -C target/image -czf QUEST-1.0.0-linux-x64.tar.gz QUEST
sha256sum QUEST-1.0.0-linux-x64.tar.gz > QUEST-1.0.0-linux-x64.tar.gz.sha256
```

Move the two files to a fresh directory for the extraction check. Runtime
builds, environment and timestamps may affect binary checksums. The build
does not promise byte-for-byte reproducibility.

## Maintainer checklist

1. Check the release version, changelog, documentation and screenshots.
2. Merge the release pull request after reviewing the diff and CI.
3. On clean, synchronised main run Maven verification and
   [the desktop test](codebase-guide.md#reproduction-and-maintenance).
   Confirm the GitHub Actions run for the same commit.
4. Build the image, verify its checksum and exercise the extracted launcher.
5. Create an annotated tag on that commit. Push the tag and use
   `gh release create --verify-tag` with the tested archive, checksum and
   release notes. Check the asset digests on GitHub.
