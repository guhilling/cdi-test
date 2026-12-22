#!/usr/bin/env python3
"""
Builds the documentation site that GitHub Pages serves at cdi-test.hilling.de.

    pip install -r .github/scripts/requirements.txt
    python3 .github/scripts/build-site.py _site

What it writes:

    index.html          the root README, as the landing page
    doc/index.html      doc/README.md, the table of contents
    doc/<name>.html     every other file in doc/, with a sidebar linking all pages
    assets/             the stylesheet, and the logos the README shows

The sidebar lists the pages in the order doc/README.md links to them, so the reading order is
written down once, where a reader sees it. A page that doc/README.md does not link to stops the
build, and so does a link that leads nowhere: a link to a page of the site that does not exist,
to a heading that is not on that page, or to a file of the repository that is not there.

Links are written for the repository, so that the files read the same on GitHub. A link to a
file in doc/ becomes a link to its page; a link to any other file becomes a link to that file
on GitHub.

The same scheme as guhilling/ai-assisted-todolist (pages.yml, build-site.py, site.css), without
what only that project has: the API contract, the instruction pages, the videos and the images.
"""
from __future__ import annotations

import html
import pathlib
import posixpath
import re
import shutil
import sys
import urllib.parse
from typing import NamedTuple

import markdown

REPO = pathlib.Path(__file__).resolve().parents[2]
SCRIPTS = pathlib.Path(__file__).resolve().parent
DOCS = REPO / "doc"
LOGOS = REPO / ".logos"

PROJECT = "cdi-test"
REPO_URL = f"https://github.com/guhilling/{PROJECT}"
SITE_URL = "https://cdi-test.hilling.de/"


# --------------------------------------------------------------------------------------------
# The page shell
# --------------------------------------------------------------------------------------------


def masthead(depth: int, current: str) -> str:
    """The bar at the top of every page. `depth` is how far the page is from the site root."""
    up = "../" * depth
    links = [
        ("Home", up or "./", "home"),
        ("Docs", f"{up}doc/", "doc"),
        ("GitHub", REPO_URL, ""),
    ]
    current_mark = ' aria-current="page"'
    nav = "\n      ".join(
        f'<a href="{href}"{current_mark if key and key == current else ""}>{text}</a>'
        for text, href, key in links
    )
    return f"""  <header class="masthead">
    <a class="masthead__home" href="{up or './'}">{PROJECT}</a>
    <nav>
      {nav}
    </nav>
  </header>"""


def footer() -> str:
    return f"""  <footer class="site-footer">
    <span>Apache-2.0</span>
    <a href="{REPO_URL}">Source on GitHub</a>
    <span>Built from <code>main</code>; every page here is generated.</span>
  </footer>"""


ANCHOR = re.compile(r"<a\s([^>]*)>(.*?)</a>", re.DOTALL)
NEW_TAB = " (opens in a new tab)"


def attribute(name: str) -> re.Pattern[str]:
    """An attribute in a tag's attribute text, by its whole name: `class=`, never `data-class=`."""
    return re.compile(rf'(^|\s){name}="([^"]*)"')


def mark_external_links(rendered: str) -> str:
    """
    Opens every link that leaves the site in a new tab, and says so.

    The class is what site.css puts a ↗ after. It is left off a link that is only an image, such
    as a badge, where the arrow would hang beside the picture. The hidden text says to a screen
    reader what the arrow says to the eye. A file on GitHub counts as another site.
    """
    site_host = urllib.parse.urlsplit(SITE_URL).hostname

    def replace(match: re.Match[str]) -> str:
        attributes, content = match.group(1), match.group(2)
        href = attribute("href").search(attributes)
        if not href or attribute("target").search(attributes):
            return match.group(0)
        destination = urllib.parse.urlsplit(href.group(2))
        if destination.scheme not in {"http", "https"} or destination.hostname == site_host:
            return match.group(0)
        if re.sub(r"<[^>]+>", "", content).strip():
            if attribute("class").search(attributes):
                attributes = attribute("class").sub(r'\1class="\2 external"', attributes, count=1)
            else:
                attributes += ' class="external"'
        attributes += ' target="_blank"'
        if attribute("rel").search(attributes):
            attributes = attribute("rel").sub(r'\1rel="\2 noopener"', attributes, count=1)
        else:
            attributes += ' rel="noopener"'
        return f'<a {attributes}>{content}<span class="visually-hidden">{NEW_TAB}</span></a>'

    return ANCHOR.sub(replace, rendered)


def page(*, title: str, description: str, depth: int, current: str, body: str) -> str:
    """One complete HTML document, shell and all."""
    up = "../" * depth
    return mark_external_links(f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{html.escape(title)}</title>
<meta name="description" content="{html.escape(description)}">
<meta name="color-scheme" content="light dark">
<link rel="stylesheet" href="{up}assets/site.css">
</head>
<body>
{masthead(depth, current)}
{body}
{footer()}
</body>
</html>
""")


# --------------------------------------------------------------------------------------------
# Links
# --------------------------------------------------------------------------------------------

LINK = re.compile(r'(href|src)="([^"#:]+)(#[^"]*)?"')


def site_path(repo_relative: str) -> str | None:
    """
    Where a file of the repository is on the site, or None if the site does not carry it.

    None is not a failure: a link to `LICENSE` or to a source folder means the file in the
    repository, and its place is on GitHub.
    """
    if repo_relative == "README.md":
        return "index.html"
    if repo_relative in {"doc", "doc/"}:
        return "doc/"
    if repo_relative.startswith("doc/") and repo_relative.endswith(".md") and "/" not in repo_relative[4:]:
        stem = repo_relative[len("doc/"):-len(".md")]
        return "doc/index.html" if stem == "README" else f"doc/{stem}.html"
    if repo_relative.startswith(".logos/"):
        return "assets/logos/" + repo_relative[len(".logos/"):]
    return None


def retarget_links(rendered: str, *, base: str, depth: int) -> str:
    """
    Rewrites the links written for the repository so that they work on the site.

    `base` is the folder of the source file, because its links are relative to that; `depth` is
    how deep the written page is, because the rewritten links are relative to it. A link to a
    file that the site does not carry goes to GitHub, and the file has to exist.
    """
    up = "../" * depth

    def replace(match: re.Match[str]) -> str:
        name, target, fragment = match.group(1), match.group(2), match.group(3) or ""
        if target.startswith(("/", "#")):
            return match.group(0)
        repo_relative = posixpath.normpath(posixpath.join(base, target))
        if repo_relative.startswith("../"):
            raise SystemExit(f"link {target} leaves the repository")
        trailing = "/" if target.endswith("/") and not repo_relative.endswith("/") else ""
        moved = site_path(repo_relative + trailing)
        if moved:
            return f'{name}="{up}{moved}{fragment}"'
        if not (REPO / repo_relative).exists():
            raise SystemExit(f"link {target} leads to {repo_relative}, which does not exist")
        kind = "tree" if (REPO / repo_relative).is_dir() else "blob"
        return f'{name}="{REPO_URL}/{kind}/main/{repo_relative}{fragment}"'

    return LINK.sub(replace, rendered)


def check_links(site: pathlib.Path) -> None:
    """
    Fails the build on a link within the site that leads nowhere: no such page, or no such
    heading on it. Links to other sites are not followed.
    """
    link = re.compile(r'(?:href|src)="([^"]+)"')
    ids = re.compile(r'\sid="([^"]+)"')
    dead: dict[str, set[str]] = {}
    for source in sorted(site.rglob("*.html")):
        for target in link.findall(source.read_text()):
            if target.startswith(("http://", "https://", "mailto:", "data:")):
                continue
            path, _, fragment = target.partition("#")
            resolved = (source.parent / path).resolve() if path else source
            if resolved.is_dir():
                resolved = resolved / "index.html"
            if not resolved.is_file():
                dead.setdefault(str(source.relative_to(site)), set()).add(target)
            elif fragment and resolved.suffix == ".html" and fragment not in ids.findall(resolved.read_text()):
                dead.setdefault(str(source.relative_to(site)), set()).add(target)
    if dead:
        for source, targets in sorted(dead.items()):
            print(f"{source}: {', '.join(sorted(targets))}", file=sys.stderr)
        raise SystemExit("the site has links that lead nowhere")
    print("every internal link resolves")


# --------------------------------------------------------------------------------------------
# The documentation
# --------------------------------------------------------------------------------------------


class DocPage(NamedTuple):
    """One page of the documentation: `key` is its file name in doc/ without `.md`."""
    key: str
    title: str


def doc_pages(docs: pathlib.Path = DOCS) -> list[DocPage]:
    """Every page but the table of contents, in the order doc/README.md links to them."""
    stems = {path.stem for path in docs.glob("*.md") if path.stem != "README"}
    linked = re.findall(r"\]\(([A-Za-z0-9_-]+)\.md[#)]", (docs / "README.md").read_text())
    ordered = list(dict.fromkeys(stem for stem in linked if stem in stems))
    if missing := sorted(stems - set(ordered)):
        raise SystemExit(f"{docs / 'README.md'} does not link to: {', '.join(name + '.md' for name in missing)}")
    return [DocPage(stem, first_heading(docs / f"{stem}.md")) for stem in ordered]


def first_heading(path: pathlib.Path) -> str:
    """A document's own `#` heading, so that the navigation calls it what it calls itself."""
    for line in path.read_text().splitlines():
        if line.startswith("# "):
            return line[2:].strip()
    return path.stem


def sidebar(pages: list[DocPage], current: str, depth: int) -> str:
    """The navigation of the documentation, marking the page being read."""
    up = "../" * depth

    def item(key: str, title: str) -> str:
        here = ' aria-current="page"' if key == current else ""
        return f'<li><a href="{up}doc/{key}.html"{here}>{html.escape(title)}</a></li>'

    entries = "\n      ".join(
        [f'<li><a href="{up}">Introduction</a></li>', item("index", "Contents")]
        + [item(p.key, p.title) for p in pages]
    )
    return f"""  <aside class="sidebar">
    <h2>Documentation</h2>
    <ul>
      {entries}
    </ul>
    <h2>Reference</h2>
    <ul>
      <li><a href="{REPO_URL}/blob/main/RELEASE-NOTES.md">Release notes</a></li>
      <li><a href="{REPO_URL}">Source on GitHub</a></li>
    </ul>
  </aside>"""


def renderer() -> markdown.Markdown:
    """
    The Markdown converter.

    `extra` brings tables. Fenced code comes from `superfences`, because the fences of `extra`
    are found only at the top level, and a code block inside a list came out as inline code.
    `toc` gives every heading an anchor. No syntax highlighting: `superfences` would use Pygments
    wherever it happens to be installed, so it is switched off rather than left to the machine.
    """
    return markdown.Markdown(
        extensions=["extra", "pymdownx.highlight", "pymdownx.superfences", "toc", "sane_lists"],
        extension_configs={
            "pymdownx.highlight": {"use_pygments": False},
            "toc": {"permalink": "#", "permalink_title": "Link to this section"},
        },
    )


def split_intro(text: str) -> tuple[str, str, str]:
    """
    A README's heading, its first paragraph, and the rest.

    The landing page shows the first two at the top, so they are taken out of the body rather
    than printed twice.
    """
    lines = text.splitlines()
    title = next((line[2:].strip() for line in lines if line.startswith("# ")), PROJECT)

    body: list[str] = []
    intro = ""
    cursor = 0
    while cursor < len(lines):
        line = lines[cursor]
        stripped = line.strip()
        if stripped.startswith("# ") and not intro:
            cursor += 1
            continue
        # The first ordinary paragraph: not a badge, not a heading, not HTML.
        if not intro and stripped and not stripped.startswith(("[!", "#", "<")):
            paragraph = []
            while cursor < len(lines) and lines[cursor].strip():
                paragraph.append(lines[cursor].strip())
                cursor += 1
            intro = " ".join(paragraph)
            continue
        body.append(line)
        cursor += 1
    return title, intro, "\n".join(body)


LIST_ITEM = re.compile(r"\s*(?:[-*+]|\d+\.)\s")
FENCE = re.compile(r"\s*(?:```|~~~)")


def underindented_blocks(text: str) -> list[int]:
    """
    The lines that start a block inside a list indented by fewer than four spaces.

    GitHub takes such a block as part of the list item. Python-Markdown ends the list there
    without a warning: the block lands outside it and the numbering starts again.
    """
    found = []
    in_list = in_fence = False
    previous = ""
    for number, line in enumerate(text.splitlines(), start=1):
        if FENCE.match(line):
            if not in_fence and in_list and not previous.strip() and 0 < len(line) - len(line.lstrip(" ")) < 4:
                found.append(number)
            in_fence = not in_fence
        elif not in_fence and line.strip():
            indent = len(line) - len(line.lstrip(" "))
            if LIST_ITEM.match(line):
                in_list = True
            elif indent == 0:
                in_list = False
            elif in_list and not previous.strip() and indent < 4:
                found.append(number)
        previous = line
    return found


def render_markdown(source: pathlib.Path, *, base: str, depth: int, text: str | None = None) -> str:
    """
    One Markdown file as HTML, with its links pointed at where the site keeps things. `text`, if
    given, is the part of the file to render.
    """
    if lines := underindented_blocks(source.read_text()):
        raise SystemExit("\n".join(
            f"{source}:{line}: indent a block inside a list by four spaces, or the site takes it out of the list"
            for line in lines
        ))
    rendered = renderer().convert(source.read_text() if text is None else text)
    try:
        return retarget_links(rendered, base=base, depth=depth)
    except SystemExit as error:
        raise SystemExit(f"{source}: {error}") from None


def build_docs(site: pathlib.Path, pages: list[DocPage]) -> None:
    """Renders doc/ into doc/ on the site, each page with the sidebar."""
    out = site / "doc"
    out.mkdir(parents=True, exist_ok=True)
    for key in ["index"] + [p.key for p in pages]:
        source = DOCS / ("README.md" if key == "index" else f"{key}.md")
        title = first_heading(source)
        body = render_markdown(source, base="doc", depth=1)
        (out / f"{key}.html").write_text(
            page(
                title=f"{title} · {PROJECT}",
                description=f"{title}: documentation of {PROJECT}.",
                depth=1,
                current="doc",
                body=f'  <div class="layout">\n{sidebar(pages, key, 1)}\n'
                f'  <main class="prose">\n{body}\n  </main>\n  </div>',
            )
        )
    print(f"rendered {len(pages) + 1} documentation pages")


def build_landing(site: pathlib.Path, pages: list[DocPage]) -> None:
    """The front page: the heading and first paragraph of the README, a few ways in, then the rest of it."""
    source = REPO / "README.md"
    title, intro, rest = split_intro(source.read_text())
    # The README points readers to this site. Here that paragraph would link to itself.
    site_address = SITE_URL.rstrip("/")
    rest = "\n\n".join(block for block in rest.split("\n\n") if site_address not in block)
    body = render_markdown(source, base="", depth=0, text=rest)
    titles = {p.key: p.title for p in pages}
    cards = [
        (titles.get("tutorial", "Tutorial"), "doc/tutorial.html", "Four tests in about ten minutes. Start here."),
        ("Documentation", "doc/", "Every page, from the life cycle of a test to the limits of cdi-test."),
        ("Source", REPO_URL, "The repository, the issues and the release notes."),
    ]
    card_html = "\n      ".join(
        f'<a class="card" href="{href}"><strong>{html.escape(name)}</strong>'
        f'<span>{html.escape(text)}</span></a>'
        for name, href, text in cards
    )
    hero = f"""  <main>
    <div class="hero">
      <div class="hero__project">
        <h1>{html.escape(title)}</h1>
        <p>{html.escape(intro)}</p>
      </div>
    </div>
    <div class="cards">
      {card_html}
    </div>
    <div class="prose">
{body}
    </div>
  </main>"""
    (site / "index.html").write_text(page(title=PROJECT, description=intro, depth=0, current="home", body=hero))


def build_assets(site: pathlib.Path) -> None:
    """The stylesheet, and the logos the README shows."""
    assets = site / "assets"
    (assets / "logos").mkdir(parents=True, exist_ok=True)
    shutil.copyfile(SCRIPTS / "site.css", assets / "site.css")
    for logo in sorted(LOGOS.glob("*.svg")):
        shutil.copyfile(logo, assets / "logos" / logo.name)


def output_directory(argument: str) -> pathlib.Path:
    """The folder to build the site in. It is deleted first, so it must lie inside the repository and must be
    neither the repository itself, nor .git, nor a folder the site is built from."""
    site = pathlib.Path(argument).resolve()
    kept = [REPO / ".git", REPO / "README.md", DOCS, SCRIPTS, LOGOS]
    if not site.is_relative_to(REPO) or site == REPO or any(path.is_relative_to(site) for path in kept):
        raise ValueError(f"not a folder for the site (it is deleted first): {site}; use a new folder inside {REPO}")
    return site


def main(argv: list[str]) -> int:
    if len(argv) != 2:
        print(f"usage: {argv[0]} <output-directory>", file=sys.stderr)
        return 1
    try:
        site = output_directory(argv[1])
    except ValueError as e:
        print(e, file=sys.stderr)
        return 2
    if site.exists():
        shutil.rmtree(site)
    site.mkdir(parents=True)
    pages = doc_pages()
    build_assets(site)
    build_docs(site, pages)
    build_landing(site, pages)
    check_links(site)
    print(f"built {site}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
