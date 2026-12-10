package br.com.forjaflow.finance.adapter.inbound.web;

import br.com.forjaflow.finance.adapter.inbound.web.dto.EntryRequest;
import br.com.forjaflow.finance.adapter.inbound.web.dto.SettlementRequest;
import br.com.forjaflow.finance.application.FinanceUseCase;
import br.com.forjaflow.finance.application.dto.EntryView;
import br.com.forjaflow.finance.application.dto.ProfitLossView;
import br.com.forjaflow.finance.application.dto.SettlementView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/finance")
@RequiredArgsConstructor
public class FinanceController {
    private final FinanceUseCase finance;

    @PostMapping("/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public EntryView createEntry(@Valid @RequestBody EntryRequest request) {
        return finance.createEntry(request.type(), request.category(), request.description(), request.amount(),
                request.currency(), request.orderId(), request.occurredAt());
    }

    @GetMapping("/entries")
    public List<EntryView> listEntries(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return finance.listEntries(from, to);
    }

    @GetMapping("/profit-loss")
    public List<ProfitLossView> profitLoss(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return finance.profitLoss(from, to);
    }

    @PostMapping("/settlements")
    @ResponseStatus(HttpStatus.CREATED)
    public SettlementView createSettlement(@Valid @RequestBody SettlementRequest request) {
        return finance.createSettlement(request.channelId(), request.externalSettlementId(), request.grossAmount(),
                request.feesAmount(), request.shippingAmount(), request.refundsAmount(), request.paidAt(),
                request.notes(), request.orderIds());
    }

    @GetMapping("/settlements")
    public List<SettlementView> listSettlements() {
        return finance.listSettlements();
    }
}
