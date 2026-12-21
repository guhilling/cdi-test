package de.hilling.junit.cdi.docs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Keeps the documentation and the code together.
 * <p>
 * Each fenced code block in the pages (the Markdown files in {@code docs/} and in the root folder) is preceded by an
 * HTML comment on the line just before it:
 * </p>
 * <ul>
 *     <li>{@code <!-- snippet: path/to/File.java#name -->}: the block is a copy of the region between the lines
 *     {@code tag::name[]} and {@code end::name[]} of that file (path from the root of the repository). Without
 *     {@code #name}, it is a copy of the whole file. Lines with {@code tag::} or {@code end::} are left out; leading
 *     and trailing spaces and empty lines do not count.</li>
 *     <li>{@code <!-- unchecked -->}: the block is not compared. Not allowed for Java.</li>
 * </ul>
 * <p>
 * The test also checks that the relative links of all pages point to files that exist, and that the start page
 * links to every other page in {@code docs/}.
 * </p>
 */
class DocumentationTest {

    private static final Path    ROOT       = Path.of(System.getProperty("cdi-test.root", "../..")).normalize()
                                                  .toAbsolutePath();
    private static final Path    DOCS       = ROOT.resolve("docs");
    private static final Pattern FENCE      = Pattern.compile("^\\s*```(.*)$");
    private static final Pattern SNIPPET    = Pattern.compile("^\\s*<!-- snippet: ([^#\\s]+)(?:#(\\S+))? -->\\s*$");
    private static final Pattern UNCHECKED  = Pattern.compile("^\\s*<!-- unchecked -->\\s*$");
    private static final Pattern LINK       = Pattern.compile("\\]\\(([^)\\s]+)(?:\\s+\"[^\"]*\")?\\)");
    private static final Pattern REFERENCE  = Pattern.compile("^\\s*\\[[^\\]]+\\]:\\s*(\\S+)");
    private static final Pattern CODE_SPAN  = Pattern.compile("`[^`]*`");

    @Test
    void codeBlocksAreCopiesOfTheirSource() {
        List<String> problems = new ArrayList<>();
        for (Path page : pages()) {
            List<String> lines = read(page);
            for (int i = 0; i < lines.size(); i++) {
                Matcher fence = FENCE.matcher(lines.get(i));
                if (!fence.matches()) {
                    continue;
                }
                String where = ROOT.relativize(page) + ":" + (i + 1);
                String language = fence.group(1).trim();
                int end = closingFence(lines, i);
                if (end < 0) {
                    problems.add(where + ": code block is not closed");
                    break;
                }
                List<String> block = lines.subList(i + 1, end);
                String marker = i > 0 ? lines.get(i - 1) : "";
                Matcher snippet = SNIPPET.matcher(marker);
                if (snippet.matches()) {
                    compare(where, block, snippet.group(1), snippet.group(2), problems);
                } else if (UNCHECKED.matcher(marker).matches()) {
                    if (language.equals("java")) {
                        problems.add(where + ": a Java block must name its source with <!-- snippet: ... -->");
                    }
                } else {
                    problems.add(where + ": code block without <!-- snippet: ... --> or <!-- unchecked --> on the"
                                 + " line before it");
                }
                i = end;
            }
        }
        assertEquals("", String.join("\n", problems));
    }

    @Test
    void relativeLinksResolve() {
        List<String> problems = new ArrayList<>();
        for (Path page : pages()) {
            for (String target : links(page)) {
                if (target.matches("^[a-z]+:.*")) {
                    continue;
                }
                String where = ROOT.relativize(page) + ": link " + target;
                if (target.contains("#")) {
                    problems.add(where + ": link to the page, not to a heading in it");
                    continue;
                }
                Path resolved = page.getParent().resolve(target).normalize();
                if (!Files.exists(resolved)) {
                    problems.add(where + ": no such file");
                } else if (page.startsWith(DOCS) && !resolved.startsWith(DOCS)) {
                    problems.add(where + ": leaves docs/, which is all that GitHub Pages publishes; use a full URL");
                }
            }
        }
        assertEquals("", String.join("\n", problems));
    }

    @Test
    void startPageLinksToEveryPage() {
        Set<String> linked = links(DOCS.resolve("index.md")).stream()
                                                            .filter(target -> !target.contains(":"))
                                                            .collect(Collectors.toCollection(TreeSet::new));
        Set<String> pages = pages().stream()
                                   .filter(page -> page.getParent().equals(DOCS))
                                   .map(page -> page.getFileName().toString())
                                   .filter(name -> !name.equals("index.md"))
                                   .collect(Collectors.toCollection(TreeSet::new));
        pages.removeAll(linked);
        assertEquals(Set.of(), pages, "pages the start page does not link to");
    }

    private static void compare(String where, List<String> block, String file, String tag, List<String> problems) {
        Path source = ROOT.resolve(file);
        if (!Files.isRegularFile(source)) {
            problems.add(where + ": no such file " + file);
            return;
        }
        List<String> region = region(read(source), tag);
        if (region == null) {
            problems.add(where + ": no region tag::" + tag + "[] ... end::" + tag + "[] in " + file);
            return;
        }
        List<String> expected = normalize(region);
        List<String> actual = normalize(block);
        if (!expected.equals(actual)) {
            int line = 0;
            while (line < expected.size() && line < actual.size() && expected.get(line).equals(actual.get(line))) {
                line++;
            }
            problems.add(where + ": differs from " + file + (tag == null ? "" : "#" + tag) + " at its line "
                         + (line + 1) + ": expected '" + (line < expected.size() ? expected.get(line) : "<end>")
                         + "' but the page has '" + (line < actual.size() ? actual.get(line) : "<end>") + "'");
        }
    }

    private static List<String> region(List<String> lines, String tag) {
        if (tag == null) {
            return lines;
        }
        int start = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).contains("tag::" + tag + "[]")) {
                start = i + 1;
            } else if (start >= 0 && lines.get(i).contains("end::" + tag + "[]")) {
                return lines.subList(start, i);
            }
        }
        return null;
    }

    private static List<String> normalize(List<String> lines) {
        return lines.stream()
                    .filter(line -> !line.contains("tag::") && !line.contains("end::"))
                    .map(String::strip)
                    .filter(line -> !line.isEmpty())
                    .collect(Collectors.toList());
    }

    private static int closingFence(List<String> lines, int opening) {
        for (int i = opening + 1; i < lines.size(); i++) {
            if (lines.get(i).strip().equals("```")) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The targets of all links of a page, outside of code blocks and code spans.
     */
    private static List<String> links(Path page) {
        List<String> targets = new ArrayList<>();
        boolean inBlock = false;
        for (String line : read(page)) {
            if (FENCE.matcher(line).matches()) {
                inBlock = !inBlock;
                continue;
            }
            if (inBlock) {
                continue;
            }
            String text = CODE_SPAN.matcher(line).replaceAll("");
            Matcher link = LINK.matcher(text);
            while (link.find()) {
                targets.add(link.group(1));
            }
            Matcher reference = REFERENCE.matcher(text);
            if (reference.find()) {
                targets.add(reference.group(1));
            }
        }
        return targets;
    }

    private static List<Path> pages() {
        List<Path> pages = new ArrayList<>();
        for (Path folder : List.of(ROOT, DOCS)) {
            try (Stream<Path> files = Files.list(folder)) {
                files.filter(file -> file.getFileName().toString().endsWith(".md"))
                     .sorted()
                     .forEach(pages::add);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        if (pages.stream().noneMatch(page -> Objects.equals(page, DOCS.resolve("index.md")))) {
            throw new IllegalStateException("no docs/index.md below " + ROOT);
        }
        return pages;
    }

    private static List<String> read(Path file) {
        try {
            return Files.readAllLines(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
