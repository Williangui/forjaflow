package br.com.forjaflow.catalog.adapter.outbound.slicing;

import java.math.BigDecimal;
import java.util.List;

public record SlicingMetadata(BigDecimal filamentGrams, Integer estimatedPrintMinutes,
                              List<SlicingFilament> filaments) {
}
