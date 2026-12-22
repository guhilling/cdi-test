"""
Pins down the command line: the site is built into a new folder inside the repository, and a folder
that must not be deleted (outside the repository, the repository itself, .git, the sources of the
site) is refused before anything is deleted.

Run with:  python3 -m unittest discover -s .github/scripts -p 'test_*.py'
"""

import contextlib
import importlib.util
import io
import pathlib
import shutil
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location("build_site", pathlib.Path(__file__).with_name("build-site.py"))
site = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(site)


def run(*argv: str) -> tuple[int, str]:
    err = io.StringIO()
    with contextlib.redirect_stderr(err), contextlib.redirect_stdout(io.StringIO()):
        code = site.main(["build-site.py", *argv])
    return code, err.getvalue()


class MainTest(unittest.TestCase):

    def test_builds_the_site_into_a_folder_of_the_repository(self):
        out = site.REPO / "target" / "build-site-test"
        self.addCleanup(shutil.rmtree, out, ignore_errors=True)
        out.mkdir(parents=True, exist_ok=True)
        (out / "stale.html").write_text("from an earlier build")

        code, _ = run(str(out))

        self.assertEqual(0, code)
        self.assertTrue((out / "index.html").is_file())
        self.assertTrue((out / "doc" / "tutorial.html").is_file())
        self.assertFalse((out / "stale.html").exists())

    def test_refuses_a_folder_outside_of_the_repository(self):
        with tempfile.TemporaryDirectory() as directory:
            marker = pathlib.Path(directory) / "keep.txt"
            marker.write_text("keep")

            code, err = run(directory)

            self.assertEqual(2, code)
            self.assertIn("not a folder for the site", err)
            self.assertTrue(marker.is_file())

    def test_refuses_the_repository_and_the_sources_of_the_site(self):
        for folder in [site.REPO, site.REPO / ".git", site.DOCS, site.SCRIPTS, site.REPO / ".github"]:
            with self.subTest(folder=folder):
                code, _ = run(str(folder))
                self.assertEqual(2, code)
                self.assertTrue(folder.exists())

    def test_needs_exactly_one_argument(self):
        self.assertEqual(1, run()[0])
        self.assertEqual(1, run("a", "b")[0])


if __name__ == "__main__":
    unittest.main()
