package br.com.forjaflow.catalog.adapter.outbound.slicing;

import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Component
public class SlicingMetadataParser {
    private static final long MAX_UNCOMPRESSED_BYTES = 25L * 1024 * 1024;
    private static final int MAX_METADATA_FILE_BYTES = 5 * 1024 * 1024;
    private static final Pattern COMMENT_VALUE = Pattern.compile(
            "(?im)^\\s*;\\s*([^=]+?)\\s*=\\s*(.*?)\\s*$");
    private static final Pattern DURATION = Pattern.compile(
            "(?:(\\d+)\\s*d)?\\s*(?:(\\d+)\\s*h)?\\s*(?:(\\d+)\\s*m)?\\s*(?:(\\d+)\\s*s)?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBER = Pattern.compile("\\d+(?:\\.\\d+)?");

    public SlicingMetadata parse(InputStream input) {
        Map<String, String> metadata = new HashMap<>();
        long totalBytes = 0;
        boolean hasEntries = false;
        try (ZipInputStream zip = new ZipInputStream(input, StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                hasEntries = true;
                if (entry.isDirectory() || !isMetadataEntry(entry.getName())) {
                    continue;
                }
                byte[] content = readBounded(zip);
                totalBytes += content.length;
                if (content.length > MAX_METADATA_FILE_BYTES || totalBytes > MAX_UNCOMPRESSED_BYTES) {
                    throw new IllegalArgumentException(ErrorMessages.THREE_MF_METADATA_TOO_LARGE);
                }
                String text = new String(content, StandardCharsets.UTF_8);
                readGcodeMetadata(text, metadata);
                if (entry.getName().toLowerCase(Locale.ROOT).endsWith(".config")) {
                    readXmlMetadata(content, metadata);
                }
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException(ErrorMessages.THREE_MF_PROJECT_UNREADABLE, exception);
        }
        if (!hasEntries) {
            throw new IllegalArgumentException(ErrorMessages.THREE_MF_PROJECT_UNREADABLE);
        }

        BigDecimal[] weights = parseDecimals(value(metadata, "filament used [g]", "filament weight [g]",
                "total filament weight [g]"));
        List<String> materials = parseList(value(metadata, "filament_type", "filament type"));
        List<String> colors = parseList(value(metadata, "filament_colour", "filament color"));
        List<SlicingFilament> filaments = new ArrayList<>();
        for (int index = 0; index < weights.length; index++) {
            if (weights[index].signum() <= 0) {
                continue;
            }
            String material = index < materials.size() ? materials.get(index) : null;
            String color = index < colors.size() ? colors.get(index) : null;
            filaments.add(new SlicingFilament(index + 1, parseMaterial(material), color, weights[index]));
        }
        BigDecimal totalWeight = List.of(weights).stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalWeight.signum() <= 0) {
            totalWeight = parseFirstDecimal(value(metadata, "total filament weight [g]", "filament weight [g]"));
        }
        Integer printMinutes = parseMinutes(value(metadata, "estimated printing time (normal mode)",
                "estimated printing time", "print time"));
        if (totalWeight.signum() <= 0 && printMinutes == null) {
            throw new IllegalArgumentException(ErrorMessages.THREE_MF_METADATA_MISSING);
        }
        return new SlicingMetadata(totalWeight, printMinutes, List.copyOf(filaments));
    }

    private static boolean isMetadataEntry(String name) {
        String normalized = name.toLowerCase(Locale.ROOT);
        return normalized.endsWith("slice_info.config")
                || (normalized.startsWith("metadata/plate_") && normalized.endsWith(".gcode"));
    }

    private static byte[] readBounded(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) != -1) {
            if ((long) output.size() + read > MAX_METADATA_FILE_BYTES) {
                throw new IllegalArgumentException(ErrorMessages.THREE_MF_METADATA_TOO_LARGE);
            }
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    private static void readGcodeMetadata(String text, Map<String, String> metadata) {
        Matcher matcher = COMMENT_VALUE.matcher(text);
        while (matcher.find()) {
            metadata.put(normalize(matcher.group(1)), matcher.group(2).trim());
        }
    }

    private static void readXmlMetadata(byte[] content, Map<String, String> metadata) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            NodeList nodes = factory.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(content)).getElementsByTagName("metadata");
            for (int index = 0; index < nodes.getLength(); index++) {
                Element element = (Element) nodes.item(index);
                String key = element.hasAttribute("key") ? element.getAttribute("key") : element.getAttribute("name");
                String value = element.hasAttribute("value") ? element.getAttribute("value") : element.getTextContent();
                if (!key.isBlank() && !value.isBlank()) {
                    metadata.put(normalize(key), value.trim());
                }
            }
        } catch (Exception exception) {
            throw new IllegalArgumentException(ErrorMessages.THREE_MF_METADATA_INVALID, exception);
        }
    }

    private static String value(Map<String, String> metadata, String... keys) {
        for (String key : keys) {
            String value = metadata.get(normalize(key));
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    private static List<String> parseList(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return List.of(value.split("[;,]")).stream().map(String::trim).toList();
    }

    private static BigDecimal[] parseDecimals(String value) {
        if (value == null || value.isBlank()) {
            return new BigDecimal[0];
        }
        String[] parts = value.split("[;,]");
        BigDecimal[] values = new BigDecimal[parts.length];
        for (int index = 0; index < parts.length; index++) {
            values[index] = parseFirstDecimal(parts[index]);
        }
        return values;
    }

    private static BigDecimal parseFirstDecimal(String value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        Matcher matcher = NUMBER.matcher(value);
        return matcher.find() ? new BigDecimal(matcher.group()) : BigDecimal.ZERO;
    }

    private static Material parseMaterial(String value) {
        if (value == null || value.isBlank()) {
            return Material.OTHER;
        }
        String baseMaterial = value.split("[-_ ]", 2)[0].toUpperCase(Locale.ROOT);
        try {
            return Material.valueOf(baseMaterial);
        } catch (IllegalArgumentException exception) {
            return Material.OTHER;
        }
    }

    private static Integer parseMinutes(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        Matcher matcher = DURATION.matcher(value.trim());
        if (!matcher.matches()) {
            return null;
        }
        int days = parseInteger(matcher.group(1));
        int hours = parseInteger(matcher.group(2));
        int minutes = parseInteger(matcher.group(3));
        int seconds = parseInteger(matcher.group(4));
        int total = days * 1440 + hours * 60 + minutes + (seconds > 0 ? 1 : 0);
        return total > 0 ? total : null;
    }

    private static int parseInteger(String value) {
        return value == null ? 0 : Integer.parseInt(value);
    }

}
