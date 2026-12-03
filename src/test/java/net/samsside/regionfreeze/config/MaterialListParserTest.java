package net.samsside.regionfreeze.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class MaterialListParserTest {

    private static final Set<String> NAMES = Set.of("SHORT_GRASS", "FERN");
    private static final Map<String, Collection<String>> TAGS =
            Map.of("minecraft:flowers", List.of("DANDELION", "POPPY"));

    private final List<String> warnings = new ArrayList<>();

    private final Function<String, Optional<String>> byName =
            n -> NAMES.contains(n) ? Optional.of(n) : Optional.empty();
    private final Function<String, Optional<Collection<String>>> byTag =
            k -> Optional.ofNullable(TAGS.get(k));

    private Set<String> parse(String... entries) {
        return MaterialListParser.parse(Arrays.asList(entries), byName, byTag, warnings::add);
    }

    @Test
    void parseNamesAnyCaseAndNamespace() {
        Set<String> result = parse("short_grass", "minecraft:FERN");
        assertEquals(Set.of("SHORT_GRASS", "FERN"), result);
        assertTrue(warnings.isEmpty());
    }

    @Test
    void parseTagsAddNamespace() {
        Set<String> result = parse("#flowers", "#minecraft:flowers");
        assertEquals(Set.of("DANDELION", "POPPY"), result);
        assertTrue(warnings.isEmpty());
    }

    @Test
    void unknownEntryWarnsAndIsSkipped() {
        Set<String> result = parse("NOPE", "FERN");
        assertEquals(Set.of("FERN"), result);
        assertEquals(List.of("NOPE"), warnings);
    }

    @Test
    void unknownTagWarnsWithOriginalEntry() {
        Set<String> result = parse("#minecraft:nothing");
        assertTrue(result.isEmpty());
        assertEquals(List.of("#minecraft:nothing"), warnings);
    }

    @Test
    void blankEntriesIgnored() {
        Set<String> result = MaterialListParser.parse(
                Arrays.asList(null, "", "   ", "FERN"), byName, byTag, warnings::add);
        assertEquals(Set.of("FERN"), result);
        assertTrue(warnings.isEmpty());
    }
}
