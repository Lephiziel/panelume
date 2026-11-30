# Release signing gate

CI uses an ephemeral debug key. A green build is not permission to publish its debug APK. Starting with this candidate, CI also uploads an aligned unsigned APK plus its SHA-256 and checked-out commit. The input is not installable.

## Authorized signing environment only

1. Select the successful **main** build and runtime workflows for the exact release commit. Confirm the commit is the intended release source, not a PR merge ref or a newer unreviewed head.
2. Download its unsigned release input artifact. Verify SOURCE_COMMIT.txt against the reviewed commit and the workflow's head SHA, and run `sha256sum -c SHA256SUMS.txt` inside the extracted folder.
3. In an authorized local signing environment with the existing original keystore, sign using Android build-tools 35.0.0. Do not copy the keystore into the repository or CI, generate a replacement, or include passwords in commands or logs. For example (paths and alias are local placeholders):

   ```sh
   "$ANDROID_HOME/build-tools/35.0.0/apksigner" sign \
     --ks /secure/path/original.keystore --ks-key-alias ORIGINAL_ALIAS \
     --v2-signing-enabled true --v3-signing-enabled true \
     --out Panelume-0.3.8.apk Panelume-unsigned.apk
   bash tools/verify-release-apk.sh Panelume-0.3.8.apk 24 0.3.8
   ```

4. Verify the certificate, v2/v3 schemes, package ID, version, alignment and SHA-256. Check versionCode increases over the previous published release. Preserve the signed APK and its checksum; the public alias Panelume.apk must be byte-identical.
5. Publish only verified artifacts with the exact source tag and preview status until the physical-device gates pass. Verify the published artifact hashes and certificate after download. Do not update README release links before publication.

The verifier checks compatibility, not source provenance; provenance is established by the reviewed main commit, CI artifact and input checksum. It cannot replace an original-key signature or a physical signed upgrade test. If the key or publication access is unavailable, stop at a candidate. Never upload the debug or unsigned APK as an installable release.

## Restricted signing environments

The CI job also exports the pinned build-tools 35.0.0 Java apksigner tool and its checksum as a short-lived Actions artifact, separate from the APK. No private keys, passwords, or credentials are included. Use only a trusted successful workflow from this repository; verify the tool checksums before executing locally. The signing environment needs Java. Native package and alignment checks remain in the full SDK environment; verify the signed APK with the exported apksigner, then run the full release gate before publication. Do not fetch a signing executable from an unverified mirror.
