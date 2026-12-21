"""
Pins down how the site shows a link that leaves it: it opens in a new tab, says so to a screen
reader, and carries the class the stylesheet puts a ↗ after -- unless the link is only an image,
such as a badge, where an arrow would hang beside the picture. A link to one of the site's own
pages, relative or absolute, stays as it is.

Run with:  python3 -m unittest discover -s .github/scripts -p 'test_*.py'
"""

import importlib.util
import pathlib
import unittest

_spec = importlib.util.spec_from_file_location("build_site", pathlib.Path(__file__).with_name("build-site.py"))
site = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(site)

NEW_TAB = '<span class="visually-hidden"> (opens in a new tab)</span>'


class ExternalLinkTest(unittest.TestCase):

    def test_opens_a_link_to_another_site_in_a_new_tab_and_marks_it(self):
        self.assertEqual(
            f'<a href="https://jakarta.ee" class="external" target="_blank" rel="noopener">Jakarta EE{NEW_TAB}</a>',
            site.mark_external_links('<a href="https://jakarta.ee">Jakarta EE</a>'),
        )

    def test_treats_a_file_on_github_as_another_site(self):
        self.assertIn(
            'class="external"',
            site.mark_external_links(f'<a href="{site.REPO_URL}/blob/main/LICENSE">LICENSE</a>'),
        )

    def test_leaves_a_link_within_the_site_alone(self):
        rendered = '<a href="../doc/mocks.html">mocks</a> <a href="#set-up">Set-up</a>'
        self.assertEqual(rendered, site.mark_external_links(rendered))

    def test_leaves_an_absolute_link_to_the_site_itself_alone(self):
        rendered = f'<a href="{site.SITE_URL}doc/">the documentation</a>'
        self.assertEqual(rendered, site.mark_external_links(rendered))

    def test_opens_an_image_link_in_a_new_tab_without_the_arrow(self):
        self.assertEqual(
            f'<a href="https://sonarcloud.io" target="_blank" rel="noopener"><img src="badge.svg" alt="Quality">{NEW_TAB}</a>',
            site.mark_external_links('<a href="https://sonarcloud.io"><img src="badge.svg" alt="Quality"></a>'),
        )

    def test_adds_to_a_class_the_link_already_has(self):
        self.assertEqual(
            f'<a class="card external" href="https://jakarta.ee" target="_blank" rel="noopener">Jakarta EE{NEW_TAB}</a>',
            site.mark_external_links('<a class="card" href="https://jakarta.ee">Jakarta EE</a>'),
        )

    def test_leaves_a_link_that_already_chooses_its_target_alone(self):
        rendered = '<a href="https://jakarta.ee" target="_self">Jakarta EE</a>'
        self.assertEqual(rendered, site.mark_external_links(rendered))

    def test_marks_a_link_that_merely_mentions_a_target(self):
        for rendered in (
            '<a href="https://example.com/docs?target=linux">docs</a>',
            '<a data-target="x" href="https://example.com">docs</a>',
            '<a href="https://example.com" title="Build target=linux">docs</a>',
        ):
            with self.subTest(rendered=rendered):
                self.assertIn('target="_blank"', site.mark_external_links(rendered))

    def test_leaves_the_sites_own_host_alone_however_it_is_written(self):
        for address in (
            "https://cdi-test.hilling.de",
            "http://cdi-test.hilling.de/doc/",
            "https://CDI-Test.Hilling.de/",
        ):
            with self.subTest(address=address):
                rendered = f'<a href="{address}">the site</a>'
                self.assertEqual(rendered, site.mark_external_links(rendered))

    def test_adds_noopener_to_a_rel_the_link_already_has(self):
        self.assertEqual(
            f'<a href="https://jakarta.ee" rel="me noopener" class="external" target="_blank">Jakarta EE{NEW_TAB}</a>',
            site.mark_external_links('<a href="https://jakarta.ee" rel="me">Jakarta EE</a>'),
        )

    def test_does_not_take_a_data_attribute_for_the_class(self):
        self.assertEqual(
            f'<a data-class="x" href="https://jakarta.ee" class="external" target="_blank" rel="noopener">Jakarta EE{NEW_TAB}</a>',
            site.mark_external_links('<a data-class="x" href="https://jakarta.ee">Jakarta EE</a>'),
        )

    def test_marks_the_links_of_every_page_masthead_and_footer_included(self):
        rendered = site.page(
            title="t", description="d", depth=1, current="doc", body='<a href="https://jakarta.ee">Jakarta EE</a>'
        )
        self.assertIn('<a href="https://jakarta.ee" class="external" target="_blank" rel="noopener">', rendered)
        self.assertIn(f'<a href="{site.REPO_URL}" class="external" target="_blank" rel="noopener">', rendered)


if __name__ == "__main__":
    unittest.main()
