import json
from pathlib import Path
import tempfile
import unittest
from package_apk import fingerprint, normalize_fingerprint, metadata_apk


class PackageTest(unittest.TestCase):
    def test_fingerprint(self):
        self.assertEqual(fingerprint("Signer #1 certificate SHA-256 digest: " + "AB" * 32 + "\n"), "ab" * 32)
        self.assertEqual(fingerprint("  Signer #1 certificate SHA-256 digest: " + ":".join(["ab"] * 32) + "\r\n"), "ab" * 32)
    def test_build_tools_37_actual_format(self):
        digest = "0900436cd0efe564c98e896f7585a209c1594a5a0b76682a27546dd6a3954875"
        output = (
            "V2 Signer: certificate DN: C=US, O=Android, CN=Android Debug\n"
            "V2 Signer: certificate SHA-256 digest: " + digest + "\n"
            "V2 Signer: certificate SHA-1 digest: 66d707b4805b7487127171107f2c3199ae8de0e1\n"
        )
        # 37.0 uses a colon between Signer and certificate.
        self.assertEqual(fingerprint(output), digest)
    def test_scheme_compatibility_and_conflicts(self):
        v2 = "V2 Signer: certificate SHA-256 digest: " + "ab" * 32
        v3 = "V3 Signer: certificate SHA-256 digest: " + "ab" * 32
        self.assertEqual(fingerprint(v2 + "\n" + v3), "ab" * 32)
        for output in (v2 + "\n" + v2, v2 + "\n" + v3.replace("ab", "cd"),
                       v2 + "\nV2 Signer #2: certificate SHA-256 digest: " + "ab" * 32):
            with self.assertRaises(ValueError):
                fingerprint(output)
    def test_reject_missing_multiple_or_bad_fingerprint(self):
        for value in ("", "Signer #1 certificate SHA-256 digest: aa", "\n".join(
                ["Signer #1 certificate SHA-256 digest: " + "ab" * 32,
                 "Signer #2 certificate SHA-256 digest: " + "cd" * 32])):
            with self.assertRaises(ValueError):
                fingerprint(value)
        with self.assertRaises(ValueError):
            normalize_fingerprint("G" * 64)
    def test_metadata(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            (folder / "app-debug.apk").write_bytes(b"test")
            (folder / "output-metadata.json").write_text(json.dumps({
                "applicationId": "vn.samsungautomation",
                "elements": [{"versionName": "0.3.0-alpha3", "outputFile": "app-debug.apk"}]}))
            self.assertEqual(metadata_apk(folder), ("0.3.0-alpha3", folder / "app-debug.apk"))
    def test_bad_metadata(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            (folder / "output-metadata.json").write_text(json.dumps({
                "applicationId": "vn.samsungautomation",
                "elements": [{"versionName": "0.3.0-alpha3", "outputFile": "../app-debug.apk"}]}))
            with self.assertRaises(ValueError):
                metadata_apk(folder)


if __name__ == "__main__":
    unittest.main()
