package de.hilling.junit.cdi.docs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Keeps the documentation and the code together.
 * <p>
 * Each fenced code block in the pages (the Markdown files in {@code doc/}, and the root pages {@link #ROOT_PAGES}) is
 * preceded by an HTML comment on the line just before it:
 * </p>
 * <ul>
 *     <li>{@code <!-- snippet: path/to/File.java#name -->}: the block is a copy of the region between the lines
 *     {@code tag::name[]} and {@code end::name[]} of that file (path from the root of the repository). Without
 *     {@code #name}, it is a copy of the whole file. Lines with {@code tag::} or {@code end::} are left out; leading
 *     and trailing spaces and empty lines do not count.</li>
 *     <li>{@code <!-- unchecked -->}: the block is not compared. Not allowed for Java.</li>
 * </ul>
 * <p>
 * The links and the order of the pages are checked by {@code .github/scripts/build-site.py}, which builds the site.
 * </p>
 */
class DocumentationTest {

    private static final Path    ROOT       = Path.of(System.getProperty("cdi-test.root", "../..")).normalize()
                                                  .toAbsolutePath();
    private static final Path    DOCS       = ROOT.resolve("doc");
    /**
     * The Markdown files of the root folder that belong to the project. Named, not listed from the folder, so that
     * files there that are not part of the repository (notes, files of other tools) do not count. A new page in the
     * root folder has to be added here.
     */
    private static final List<String> ROOT_PAGES = List.of("README.md", "RELEASE-NOTES.md", "CONTRIBUTING.md",
                                                            "SECURITY.md");
    private static final Pattern FENCE      = Pattern.compile("^\\s*```(.*)$");
    private static final Pattern SNIPPET    = Pattern.compile("^\\s*<!-- snippet: ([^#\\s]+)(?:#(\\S+))? -->\\s*$");
    private static final Pattern UNCHECKED  = Pattern.compile("^\\s*<!-- unchecked -->\\s*$");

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

    private static List<Path> pages() {
        List<Path> pages = new ArrayList<>();
        for (String name : ROOT_PAGES) {
            Path page = ROOT.resolve(name);
            if (!Files.isRegularFile(page)) {
                throw new IllegalStateException("root page " + name + " is missing below " + ROOT
                                                + "; update ROOT_PAGES if it was renamed or removed");
            }
            pages.add(page);
        }
        try (Stream<Path> files = Files.list(DOCS)) {
            files.filter(file -> file.getFileName().toString().endsWith(".md"))
                 .sorted()
                 .forEach(pages::add);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (pages.stream().noneMatch(page -> Objects.equals(page, DOCS.resolve("README.md")))) {
            throw new IllegalStateException("no doc/README.md below " + ROOT);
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
