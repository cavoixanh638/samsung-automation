import json
from pathlib import Path
import tempfile
import unittest
from package_apk import fingerprint, normalize_fingerprint, metadata_apk


class PackageTest(unittest.TestCase):
    def test_fingerprint(self):
        self.assertEqual(fingerprint("Signer #1 certificate SHA-256 digest: " + "AB" * 32 + "\n"), "ab" * 32)
        self.assertEqual(fingerprint("  Signer #1 certificate SHA-256 digest: " + ":".join(["ab"] * 32) + "\r\n"), "ab" * 32)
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
