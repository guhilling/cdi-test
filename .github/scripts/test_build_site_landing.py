"""
Pins down the landing page: its top shows the heading and the first paragraph of the README, and
the body below does not repeat them, nor the paragraph that points to the site itself.

Run with:  python3 -m unittest discover -s .github/scripts -p 'test_*.py'
"""

import re
import importlib.util
import pathlib
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location("build_site", pathlib.Path(__file__).with_name("build-site.py"))
site = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(site)


class LandingTest(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        with tempfile.TemporaryDirectory() as directory:
            site.build_landing(pathlib.Path(directory), site.doc_pages())
            cls.landing = (pathlib.Path(directory) / "index.html").read_text()

    def test_takes_the_heading_and_the_first_paragraph_of_the_readme(self):
        hero = re.search(r'<div class="hero__project">\s*<h1>(.*?)</h1>\s*<p>(.*?)</p>', self.landing, re.DOTALL)
        self.assertIsNotNone(hero)
        self.assertEqual("cdi-test", hero.group(1))
        self.assertTrue(hero.group(2).startswith("cdi-test is a JUnit extension"))

    def test_does_not_repeat_them_below(self):
        body = self.landing[self.landing.index('<div class="prose">'):]
        self.assertNotIn("<h1", body)
        self.assertNotIn("cdi-test is a JUnit extension", body)

    def test_leaves_out_the_paragraph_that_points_to_the_site_itself(self):
        body = self.landing[self.landing.index('<div class="prose">'):]
        self.assertNotIn(site.SITE_URL.rstrip("/"), body)

    def test_leads_from_the_first_card_to_the_tutorial(self):
        self.assertRegex(self.landing, r'<div class="cards">\s*<a class="card" href="doc/tutorial.html">')


if __name__ == "__main__":
    unittest.main()
