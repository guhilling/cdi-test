"""
Pins down the order of the documentation: the sidebar lists the pages in the order doc/README.md
links to them, and a page that doc/README.md does not link to stops the build.

Run with:  python3 -m unittest discover -s .github/scripts -p 'test_*.py'
"""

import importlib.util
import pathlib
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location("build_site", pathlib.Path(__file__).with_name("build-site.py"))
site = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(site)


class PagesTest(unittest.TestCase):

    def write(self, directory: str, files: dict[str, str]) -> pathlib.Path:
        docs = pathlib.Path(directory)
        for name, text in files.items():
            (docs / name).write_text(text)
        return docs

    def test_orders_the_pages_as_the_table_of_contents_links_them(self):
        with tempfile.TemporaryDirectory() as directory:
            docs = self.write(directory, {
                "README.md": "- [Second](b.md)\n- [First](a.md)\n- [Again](b.md#x)\n",
                "a.md": "# Page A\n",
                "b.md": "# Page B\n",
            })
            self.assertEqual(
                [site.DocPage("b", "Page B"), site.DocPage("a", "Page A")], site.doc_pages(docs)
            )

    def test_stops_the_build_on_a_page_the_table_of_contents_leaves_out(self):
        with tempfile.TemporaryDirectory() as directory:
            docs = self.write(directory, {"README.md": "- [A](a.md)\n", "a.md": "# A\n", "b.md": "# B\n"})
            with self.assertRaisesRegex(SystemExit, "does not link to: b.md"):
                site.doc_pages(docs)

    def test_lists_every_page_of_doc(self):
        pages = site.doc_pages()
        self.assertEqual("tutorial", pages[0].key)
        self.assertEqual(sorted(p.stem for p in site.DOCS.glob("*.md") if p.stem != "README"),
                         sorted(p.key for p in pages))

    def test_marks_the_page_being_read_in_the_sidebar(self):
        pages = [site.DocPage("a", "Page A"), site.DocPage("b", "Page B")]
        rendered = site.sidebar(pages, "b", 1)
        self.assertIn('<a href="../doc/b.html" aria-current="page">Page B</a>', rendered)
        self.assertIn('<a href="../doc/a.html">Page A</a>', rendered)
        self.assertLess(rendered.index("Page A"), rendered.index("Page B"))


if __name__ == "__main__":
    unittest.main()
