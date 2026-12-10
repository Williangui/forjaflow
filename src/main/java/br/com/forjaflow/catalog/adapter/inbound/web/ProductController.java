package br.com.forjaflow.catalog.adapter.inbound.web;

import br.com.forjaflow.catalog.adapter.inbound.web.dto.*;
import br.com.forjaflow.catalog.application.ProductUseCase;
import br.com.forjaflow.catalog.domain.VariationFilament;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductUseCase products;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request) {
        return ProductResponse.from(products.create(request.sku(), request.name()));
    }

    @GetMapping
    public List<ProductResponse> list() {
        return products.list().stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable UUID id) {
        return ProductResponse.from(products.get(id));
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable UUID id, @Valid @RequestBody ProductRequest request) {
        return ProductResponse.from(products.update(id, request.sku(), request.name()));
    }

    @PostMapping("/{id}/variations")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse addVariation(@PathVariable UUID id, @Valid @RequestBody VariationRequest request) {
        return ProductResponse.from(products.addVariation(id, request.sku(), request.name()));
    }

    @PutMapping("/variations/{variationId}/slicing")
    public SlicingResponse updateSlicing(@PathVariable UUID variationId, @Valid @RequestBody SlicingRequest request) {
        return SlicingResponse.from(products.updateSlicing(variationId, request.slicingFileKey(),
                request.filamentGrams(), request.estimatedPrintMinutes(), request.packagingCost(),
                request.filaments().stream().map(item -> new VariationFilament(
                                item.slotNumber(), item.material(), item.color(), item.grams()))
                        .collect(Collectors.toSet())));
    }

    @DeleteMapping("/{id}")
    public ProductResponse deactivate(@PathVariable UUID id) {
        return ProductResponse.from(products.deactivate(id));
    }

}
