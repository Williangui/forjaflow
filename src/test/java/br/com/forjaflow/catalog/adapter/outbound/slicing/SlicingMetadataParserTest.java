package br.com.forjaflow.catalog.adapter.outbound.slicing;

import br.com.forjaflow.catalog.domain.Material;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SlicingMetadataParserTest {
    private final SlicingMetadataParser parser = new SlicingMetadataParser();

    @Test
    void extractsPerSlotFilamentAndPrintTimeFromSlicerGcode() throws Exception {
        String metadata = """
                ; estimated printing time (normal mode) = 1h 2m 3s
                ; filament used [g] = 12.5, 3.25
                ; filament_type = PLA;PETG
                ; filament_colour = #112233;#445566
                """;
        SlicingMetadata result = parser.parse(
                new ByteArrayInputStream(createArchive("Metadata/plate_1.gcode", metadata)));

        assertThat(result.filamentGrams()).isEqualByComparingTo("15.75");
        assertThat(result.estimatedPrintMinutes()).isEqualTo(63);
        assertThat(result.filaments()).extracting(SlicingFilament::material)
                .containsExactly(Material.PLA, Material.PETG);
        assertThat(result.filaments()).extracting(SlicingFilament::color)
                .containsExactly("#112233", "#445566");
    }

    @Test
    void rejectsNonZipFilesAsInvalidSlicingProjects() {
        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream("not a zip".getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not a readable 3MF");
    }

    @Test
    void reportsArchiveReadFailures() {
        java.io.InputStream broken = new java.io.InputStream() {
            @Override
            public int read() throws java.io.IOException {
                throw new java.io.IOException("read failed");
            }
        };

        assertThatThrownBy(() -> parser.parse(broken))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not a readable 3MF");
    }

    @Test
    void extractsXmlMetadataAndUsesFallbackMaterialValues() throws Exception {
        String metadata = """
                <root>
                  <metadata key="total filament weight [g]" value="25.5"/>
                  <metadata name="estimated printing time" value="1d 2h 3m 1s"/>
                </root>
                """;

        SlicingMetadata result = parser.parse(new ByteArrayInputStream(
                createArchive(Map.of("Metadata/slice_info.config", metadata))));

        assertThat(result.filamentGrams()).isEqualByComparingTo("25.5");
        assertThat(result.estimatedPrintMinutes()).isEqualTo(1564);
        assertThat(result.filaments()).extracting(SlicingFilament::material)
                .containsExactly(Material.OTHER);
    }

    @Test
    void rejectsArchivesWithoutMetadataAndInvalidXml() throws Exception {
        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(createArchive(Map.of("readme.txt", "notes")))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("metadata");
        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(
                createArchive(Map.of("Metadata/slice_info.config", "<root>")))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid");
        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(createArchive(Map.of()))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not a readable 3MF");
    }

    @Test
    void mapsUnknownMaterialAndInvalidPrintDurationToFallbacks() throws Exception {
        String metadata = """
                ; filament used [g] = 0, 2
                ; filament_type = PLA;unknown-material
                ; estimated printing time = someday
                """;

        SlicingMetadata result = parser.parse(new ByteArrayInputStream(
                createArchive("Metadata/plate_1.gcode", metadata)));

        assertThat(result.filamentGrams()).isEqualByComparingTo("2");
        assertThat(result.estimatedPrintMinutes()).isNull();
        assertThat(result.filaments()).extracting(SlicingFilament::material)
                .containsExactly(Material.OTHER);
        assertThat(result.filaments()).extracting(SlicingFilament::slotNumber)
                .containsExactly(2);
    }

    @Test
    void skipsDirectoryEntriesWhenReadingMetadata() throws Exception {
        SlicingMetadata result = parser.parse(new ByteArrayInputStream(createArchive(Map.of(
                "Metadata/", "",
                "Metadata/plate_1.gcode", "; filament used [g] = 1"))));

        assertThat(result.filamentGrams()).isEqualByComparingTo("1");
    }

    @Test
    void rejectsMetadataFilesLargerThanTheConfiguredLimit() throws Exception {
        String oversized = "x".repeat(5 * 1024 * 1024 + 1);

        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(
                createArchive(Map.of("Metadata/plate_1.gcode", oversized)))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exceeds");
    }

    @Test
    void rejectsTotalMetadataSizeAcrossMultipleEntries() throws Exception {
        String metadata = "x".repeat(5 * 1024 * 1024);
        Map<String, String> files = new java.util.LinkedHashMap<>();
        for (int index = 1; index <= 6; index++) {
            files.put("Metadata/plate_" + index + ".gcode", metadata);
        }

        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(createArchive(files))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exceeds");
    }

    private static byte[] createArchive(String name, String content) throws Exception {
        return createArchive(Map.of(name, content));
    }

    private static byte[] createArchive(Map<String, String> files) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, String> file : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write(file.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return output.toByteArray();
    }
}
