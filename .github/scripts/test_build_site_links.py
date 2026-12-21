"""
Pins down where a link written for the repository leads on the site: a page of doc/ to its page,
the root README to the landing page, any other file to GitHub -- and that a link to a file that
is not there stops the build.

Run with:  python3 -m unittest discover -s .github/scripts -p 'test_*.py'
"""

import importlib.util
import pathlib
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location("build_site", pathlib.Path(__file__).with_name("build-site.py"))
site = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(site)


class LinkTest(unittest.TestCase):

    def test_leads_a_document_to_its_page(self):
        self.assertEqual(
            '<a href="../doc/mocks.html">', site.retarget_links('<a href="mocks.md">', base="doc", depth=1)
        )

    def test_leads_the_table_of_contents_to_the_index_of_doc(self):
        self.assertEqual(
            '<a href="doc/index.html">', site.retarget_links('<a href="doc/README.md">', base="", depth=0)
        )

    def test_leads_the_root_readme_to_the_landing_page(self):
        self.assertEqual(
            '<a href="../index.html">', site.retarget_links('<a href="../README.md">', base="doc", depth=1)
        )

    def test_keeps_a_fragment(self):
        self.assertEqual(
            '<a href="../doc/index.html#requirements">',
            site.retarget_links('<a href="README.md#requirements">', base="doc", depth=1),
        )

    def test_leads_another_file_to_github(self):
        self.assertEqual(
            f'<a href="{site.REPO_URL}/blob/main/RELEASE-NOTES.md">',
            site.retarget_links('<a href="../RELEASE-NOTES.md">', base="doc", depth=1),
        )

    def test_leads_a_folder_to_its_tree_on_github(self):
        self.assertEqual(
            f'<a href="{site.REPO_URL}/tree/main/integration-tests/docs-examples">',
            site.retarget_links('<a href="../integration-tests/docs-examples">', base="doc", depth=1),
        )

    def test_takes_the_logos_from_the_site(self):
        self.assertEqual(
            '<img src="assets/logos/jetbrains-variant-2.svg">',
            site.retarget_links('<img src=".logos/jetbrains-variant-2.svg">', base="", depth=0),
        )

    def test_leaves_links_to_other_sites_and_headings_alone(self):
        rendered = '<a href="https://jakarta.ee">Jakarta EE</a> <a href="#set-up">Set-up</a>'
        self.assertEqual(rendered, site.retarget_links(rendered, base="doc", depth=1))

    def test_stops_the_build_on_a_link_to_a_file_that_is_not_there(self):
        with self.assertRaisesRegex(SystemExit, "CONTRIBUTE.md, which does not exist"):
            site.retarget_links('<a href="CONTRIBUTE.md">', base="", depth=0)

    def test_stops_the_build_on_a_link_out_of_the_repository(self):
        with self.assertRaisesRegex(SystemExit, "leaves the repository"):
            site.retarget_links('<a href="../../elsewhere.md">', base="doc", depth=1)


class CheckLinksTest(unittest.TestCase):

    def check(self, pages: dict[str, str]) -> None:
        with tempfile.TemporaryDirectory() as directory:
            root = pathlib.Path(directory)
            for name, body in pages.items():
                (root / name).parent.mkdir(parents=True, exist_ok=True)
                (root / name).write_text(body)
            site.check_links(root)

    def test_accepts_links_to_pages_folders_and_headings_that_exist(self):
        self.check({
            "index.html": '<a href="doc/">Docs</a> <a href="doc/a.html#b">B</a> <a href="https://example.com/x">x</a>',
            "doc/index.html": '<a href="../">Home</a> <a href="#top">top</a><h1 id="top">Top</h1>',
            "doc/a.html": '<h2 id="b">B</h2>',
        })

    def test_stops_the_build_on_a_page_that_is_not_there(self):
        with self.assertRaisesRegex(SystemExit, "lead nowhere"):
            self.check({"index.html": '<a href="doc/missing.html">Missing</a>'})

    def test_stops_the_build_on_a_heading_that_is_not_there(self):
        with self.assertRaisesRegex(SystemExit, "lead nowhere"):
            self.check({"index.html": '<a href="a.html#c">C</a>', "a.html": '<h2 id="b">B</h2>'})


if __name__ == "__main__":
    unittest.main()
