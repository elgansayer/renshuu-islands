"""Tests for the release-notes drafter. Run: python3 android/tools/test_changelog.py"""
import os
import pathlib
import subprocess
import sys
import tempfile
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import changelog  # noqa: E402


class NotesTest(unittest.TestCase):
    def test_titles_become_bullets_once_each(self):
        self.assertEqual(changelog.notes(["Add a sleep timer", "Fix kana drills.", "Add a sleep timer"]),
                         "• Add a sleep timer.\n• Fix kana drills.")

    def test_nothing_merged_still_says_something(self):
        self.assertEqual(changelog.notes([]), changelog.MORE)

    def test_long_lists_stay_within_the_play_limit(self):
        titles = [f"Improve screen number {i} with a fairly long description of the change" for i in range(30)]
        text = changelog.notes(titles)
        self.assertLessEqual(len(text), changelog.LIMIT)
        self.assertTrue(text.endswith(changelog.MORE))
        self.assertIn("screen number 0 ", text)

    def test_a_list_that_just_fits_has_no_closing_line(self):
        titles = ["x" * 200, "y" * 200]
        self.assertEqual(changelog.notes(titles), f"• {'x' * 200}.\n• {'y' * 200}.")

    def test_only_app_changes_count_as_user_facing(self):
        self.assertTrue(changelog.user_facing(["README.md", "android/app/src/main/java/A.kt"]))
        self.assertTrue(changelog.user_facing(["android/contentgen/src/main/kotlin/Gen.kt"]))
        self.assertFalse(changelog.user_facing(["android/app/src/test/java/ATest.kt", "docs/test.md",
                                                "android/fastlane/metadata/android/en-GB/title.txt"]))


class MergedTitlesTest(unittest.TestCase):
    def test_reads_pull_request_titles_since_the_tag(self):
        with tempfile.TemporaryDirectory() as repo:
            def git(*args):
                subprocess.run(["git", "-C", repo, "-c", "user.name=t", "-c", "user.email=t@example.invalid",
                                *args], check=True, capture_output=True)

            def merge(branch, path, title):
                git("checkout", "-q", "-b", branch, "main")
                file = pathlib.Path(repo, path)
                file.parent.mkdir(parents=True, exist_ok=True)
                file.write_text(branch)
                git("add", path)
                git("commit", "-q", "-m", "work")
                git("checkout", "-q", "main")
                git("merge", "-q", "--no-ff", branch, "-m", f"Merge pull request from {branch}\n\n{title}")

            git("init", "-q", "-b", "main")
            git("commit", "-q", "--allow-empty", "-m", "start")
            merge("old", "android/app/src/main/Old.kt", "Released before")
            git("tag", "v1.0.0")
            merge("timer", "android/app/src/main/Timer.kt", "Add a sleep timer")
            merge("docs", "docs/index.md", "Reword the website")
            merge("content", "android/contentgen/src/main/Gen.kt", "More N4 islands")

            cwd = pathlib.Path.cwd()
            try:
                os.chdir(repo)
                self.assertEqual(changelog.last_tag(), "v1.0.0")
                self.assertEqual(changelog.merged_titles("v1.0.0"), ["Add a sleep timer", "More N4 islands"])
                self.assertEqual(changelog.merged_titles(""), ["Released before", "Add a sleep timer", "More N4 islands"])
            finally:
                os.chdir(cwd)


if __name__ == "__main__":
    unittest.main()
