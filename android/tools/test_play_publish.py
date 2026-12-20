"""Offline test of play_publish.py: real google-auth service-account sign-in and every Play API
call, against a local mock server. Run from the repository root with `make test-publish`."""
import http.server
import json
import pathlib
import sys
import tempfile
import threading
import unittest

from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import rsa

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import play_publish  # noqa: E402

PREFIX = f"/androidpublisher/v3/applications/{play_publish.PACKAGE}/edits"


class MockPlay(http.server.BaseHTTPRequestHandler):
    calls: list = []
    fail_track = False

    def log_message(self, *args):
        pass

    def _reply(self, code, body):
        data = json.dumps(body).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def _handle(self):
        n = int(self.headers.get("Content-Length") or 0)
        body = self.rfile.read(n) if n else b""
        path = self.path.split("?")[0]
        MockPlay.calls.append((self.command, path, self.headers.get("Authorization"), body))
        if path == "/token":
            return self._reply(200, {"access_token": "mock-token", "expires_in": 3600, "token_type": "Bearer"})
        if self.headers.get("Authorization") != "Bearer mock-token":
            return self._reply(401, {"error": "no token"})
        if path == PREFIX:
            return self._reply(200, {"id": "e1"})
        if path.endswith("/bundles"):
            return self._reply(200, {"versionCode": 10000})
        if "/tracks/" in path and MockPlay.fail_track:
            return self._reply(403, {"error": "forbidden"})
        return self._reply(200, {})

    do_GET = do_POST = do_PUT = do_DELETE = _handle


class PlayPublishTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), MockPlay)
        threading.Thread(target=cls.server.serve_forever, daemon=True).start()
        cls.base = f"http://127.0.0.1:{cls.server.server_port}"
        cls.tmp = pathlib.Path(tempfile.mkdtemp())
        pem = rsa.generate_private_key(public_exponent=65537, key_size=2048).private_bytes(
            serialization.Encoding.PEM, serialization.PrivateFormat.PKCS8, serialization.NoEncryption()).decode()
        cls.key = cls.tmp / "key.json"
        cls.key.write_text(json.dumps({
            "type": "service_account", "project_id": "test", "private_key_id": "k1", "private_key": pem,
            "client_email": "publisher@test.iam.gserviceaccount.com", "client_id": "1",
            "token_uri": f"{cls.base}/token",
        }))
        cls.aab = cls.tmp / "app.aab"
        cls.aab.write_bytes(b"PK\x03\x04 fake bundle")
        cls.notes = cls.tmp / "notes.txt"
        cls.notes.write_text("First release.\n")

    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()

    def setUp(self):
        MockPlay.calls = []
        MockPlay.fail_track = False

    def run_cli(self, *args):
        return play_publish.main([*args, "--key", str(self.key), "--api", self.base])

    def test_bundle_upload_puts_the_release_on_the_track_and_commits(self):
        self.assertEqual(0, self.run_cli("bundle", "--aab", str(self.aab), "--track", "internal", "--notes", str(self.notes)))
        steps = [(m, p) for m, p, _, _ in MockPlay.calls]
        self.assertEqual([
            ("POST", "/token"),
            ("POST", PREFIX),
            ("POST", f"/upload{PREFIX}/e1/bundles"),
            ("PUT", f"{PREFIX}/e1/tracks/internal"),
            ("POST", f"{PREFIX}/e1:commit"),
        ], steps)
        self.assertEqual(b"PK\x03\x04 fake bundle", MockPlay.calls[2][3])
        track = json.loads(MockPlay.calls[3][3])
        self.assertEqual({"track": "internal", "releases": [{
            "versionCodes": ["10000"], "status": "completed",
            "releaseNotes": [{"language": "en-GB", "text": "First release."}]}]}, track)

    def test_a_failed_step_never_commits(self):
        MockPlay.fail_track = True
        self.assertEqual(1, self.run_cli("bundle", "--aab", str(self.aab)))
        self.assertNotIn(("POST", f"{PREFIX}/e1:commit"), [(m, p) for m, p, _, _ in MockPlay.calls])

    def test_staged_rollout_needs_a_fraction(self):
        self.assertEqual(1, self.run_cli("bundle", "--aab", str(self.aab), "--status", "inProgress"))
        self.assertEqual([], MockPlay.calls)

    def test_listing_uploads_the_repository_text_and_images(self):
        self.assertEqual(0, self.run_cli("listing", "--images"))
        steps = [(m, p) for m, p, _, _ in MockPlay.calls]
        listing = next(json.loads(b) for m, p, _, b in MockPlay.calls if m == "PUT" and p.endswith("/listings/en-GB"))
        self.assertEqual("Shima Sanpo: Japanese by Ear", listing["title"])
        self.assertIn(("DELETE", f"{PREFIX}/e1/listings/en-GB/phoneScreenshots"), steps)
        shots = [p for m, p in steps if m == "POST" and p.endswith("/phoneScreenshots")]
        self.assertGreaterEqual(len(shots), 2)
        self.assertEqual(("POST", f"{PREFIX}/e1:commit"), steps[-1])


if __name__ == "__main__":
    unittest.main()
