package bot;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Era 3 architectural guardrails for suites built from the {@code bot-project} template:
 * <ul>
 *     <li>Valid syntax and unique, non-case-colliding keys in {@code src/main/resources/locators}</li>
 *     <li>Zero {@code sleep()} calls across suite source</li>
 *     <li>Zero legacy {@code bot.shared.lang.*} lexicon boilerplate or {@code ControlResolver} reflection</li>
 *     <li>Zero raw {@code WebElement.click()} calls bypassing framework action screenshots</li>
 *     <li>Structural validity for populated {@code .grid} baselines under {@code src/main/resources/grids}</li>
 * </ul>
 */
class SuiteGuardrailTest {

    private static final Path MAIN_JAVA = Path.of("src/main/java");
    private static final Path LOCATORS_FILE = Path.of("src/main/resources/locators");
    private static final Path GRIDS_DIR = Path.of("src/main/resources/grids");
    private static final Pattern SLEEP_CALL = Pattern.compile("\\b(?:Thread\\.)?sleep\\s*\\(");
    private static final Pattern RAW_CLICK = Pattern.compile("\\.click\\s*\\(");

    @Test
    void locatorsFileHasValidSyntaxAndUniqueKeys() throws IOException {

        assertTrue(Files.isRegularFile(LOCATORS_FILE), "Missing locators file: " + LOCATORS_FILE);

        final Map<String, String> keys = new LinkedHashMap<>();
        final Set<String> lowerKeys = new HashSet<>();
        final List<String> lines = Files.readAllLines(LOCATORS_FILE, StandardCharsets.UTF_8);

        for (int i = 0; i < lines.size(); i++) {
            final String raw = lines.get(i).trim();
            if (raw.isEmpty() || raw.startsWith("#")) continue;

            final String[] parts = raw.split("==", 2);
            assertEquals(2, parts.length, "Malformed locator line " + (i + 1) + ": " + raw);

            final String key = parts[0].trim();
            final String selector = parts[1].trim();
            assertFalse(key.isEmpty(), "Blank locator key at line " + (i + 1));
            assertFalse(selector.isEmpty(), "Blank selector for locator '" + key + "' at line " + (i + 1));
            assertFalse(keys.containsKey(key), "Duplicate locator key '" + key + "' at line " + (i + 1));
            assertTrue(lowerKeys.add(key.toLowerCase(Locale.ROOT)),
                    "Case-colliding locator key '" + key + "' at line " + (i + 1));
            keys.put(key, selector);
        }
    }

    @Test
    void noSleepCallsInSuiteSource() throws IOException {

        final List<String> offenders = findMatchingLines(SLEEP_CALL);
        assertEquals(List.of(), offenders, "Suite source must use deterministic waits instead of sleep()");
    }

    @Test
    void noLexiconPackageOrControlResolverRemains() throws IOException {

        assertFalse(Files.exists(MAIN_JAVA.resolve("bot/shared/lang")),
                "bot.shared.lang lexicon directory must not exist in Era 3 suites");
        assertFalse(Files.exists(MAIN_JAVA.resolve("bot/shared/util/ControlResolver.java")),
                "ControlResolver must not exist in Era 3 suites");

        final List<String> offenders = new ArrayList<>();
        try (final Stream<Path> files = Files.walk(MAIN_JAVA)) {
            for (final Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                final String content = Files.readString(file, StandardCharsets.UTF_8);
                if (content.contains("bot.shared.lang.") || content.contains("ControlResolver")) {
                    offenders.add(MAIN_JAVA.relativize(file).toString());
                }
            }
        }
        assertEquals(List.of(), offenders, "Suite source must not reference bot.shared.lang or ControlResolver");
    }

    @Test
    void noRawElementClickCallsBypassActionScreenshots() throws IOException {

        final List<String> offenders = findMatchingLines(RAW_CLICK);
        assertEquals(List.of(), offenders,
                "Suite source must use framework clickOn(...) instead of raw WebElement.click() so action screenshots are captured");
    }

    @Test
    void populatedGridFilesRespectStructuralInvariants() throws IOException {

        if (!Files.isDirectory(GRIDS_DIR)) {
            return;
        }
        try (final Stream<Path> files = Files.walk(GRIDS_DIR)) {
            for (final Path gridFile : files.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".grid")).toList()) {
                final String content = Files.readString(gridFile, StandardCharsets.UTF_8);
                if (content.isBlank()) {
                    continue; // Allow empty starter template placeholder
                }
                final Properties props = new Properties();
                props.load(new StringReader(content));
                assertNotNull(props.getProperty("resolution"), "Missing resolution in " + gridFile);
                assertNotNull(props.getProperty("colours"), "Missing colours in " + gridFile);
                if (null != props.getProperty("colours.amount")) {
                    final String ignore = props.getProperty("colours.ignore", "");
                    assertTrue(ignore.contains("order"),
                            "Grid file with colours.amount must ignore order (Checklist rule): " + gridFile);
                }
            }
        }
    }

    private static List<String> findMatchingLines(final Pattern pattern) throws IOException {

        final List<String> offenders = new ArrayList<>();
        try (final Stream<Path> files = Files.walk(MAIN_JAVA)) {
            for (final Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                final List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                for (int i = 0; i < lines.size(); i++) {
                    final String line = lines.get(i).trim();
                    if (line.startsWith("//") || line.startsWith("*")) continue;
                    if (pattern.matcher(line).find()) {
                        offenders.add(MAIN_JAVA.relativize(file) + ":" + (i + 1) + " -> " + line);
                    }
                }
            }
        }
        return offenders;
    }
}
